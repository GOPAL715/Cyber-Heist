package com.cyberheist.boss;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.daily.DailyChallengeService;
import com.cyberheist.daily.DailyChallengeView;
import com.cyberheist.daily.DailyMetric;
import com.cyberheist.daily.PlayerDailyCounter;
import com.cyberheist.daily.PlayerDailyCounterRepository;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/**
 * A solved boss stage counts as one puzzle toward today's daily total.
 *
 * <p>The daily puzzle total is what {@code DAILY_PUZZLES_2} and
 * {@code DAILY_PUZZLES_3} are measured against, so a boss fight now moves the same
 * daily numbers a mission does. What these tests hold fixed is the harder part:
 * the count must move <em>once</em>. A boss stage is a single-submission resource
 * guarded by a pessimistic write lock, and the count is written inside the same
 * transaction as the stage it belongs to, so a retried request, a concurrent
 * duplicate and a request against a fight that is already over all leave the
 * total exactly where it was.
 *
 * <p>The duplication cases are driven through real HTTP requests against real
 * transactions. Nothing here mocks the race away: the two concurrent submissions
 * in {@link #concurrentDuplicateCountsOnce()} contend for the same rows in the
 * database, and the winner is whichever transaction the database lets through
 * first.
 */
class BossDailyPuzzleMetricIntegrationTest extends IntegrationTestSupport {

    private static final String DAILY = "/api/v1/player/daily";

    @Autowired
    private DailyChallengeService dailyChallenges;

    @Autowired
    private PlayerDailyCounterRepository counters;

    private ExecutorService executor;

    @AfterEach
    void shutdown() throws Exception {
        if (executor != null) {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    // -----------------------------------------------------------------
    // A. A successful stage increments the daily metric.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("a solved boss stage counts exactly one puzzle against today's total")
    void solvedStageCountsOnePuzzle() throws Exception {
        String email = "bpm_count@example.com";
        String token = signInNewPlayer("bpm_count", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        assertThat(puzzleCount(userId, today))
                .as("nothing is counted before a puzzle is solved")
                .isZero();

        startBoss(token, bossId("THE_FIREWALL"));
        JsonNode state = submitBossStage(token, email, correctBossAnswer(token, email));

        assertThat(state.path("currentStage").asInt())
                .as("the stage was cleared")
                .isEqualTo(2);
        assertThat(stagePuzzle(email, 1).getStatus())
                .as("the stage's own puzzle is the accepted one")
                .isEqualTo(PuzzleAttemptStatus.SUCCEEDED);
        assertThat(puzzleCount(userId, today))
                .as("one solved stage is one puzzle")
                .isEqualTo(1);
    }

    @Test
    @DisplayName("every stage of a fight is counted, and the victory counts the last one too")
    void everyStageIsCounted() throws Exception {
        String email = "bpm_all@example.com";
        String token = signInNewPlayer("bpm_all", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        submitBossStage(token, email, correctBossAnswer(token, email));
        assertThat(puzzleCount(userId, today)).isEqualTo(1);

        submitBossStage(token, email, correctBossAnswer(token, email));
        assertThat(puzzleCount(userId, today)).isEqualTo(2);

        JsonNode victory = submitBossStage(token, email, correctBossAnswer(token, email));
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
        assertThat(puzzleCount(userId, today))
                .as("the stage that won the fight is a solved puzzle as well")
                .isEqualTo(3);
    }

    @Test
    @DisplayName("today's objectives are measured against the boss stage that was solved")
    void dailyObjectivesReflectTheCount() throws Exception {
        String email = "bpm_objective@example.com";
        String token = signInNewPlayer("bpm_objective", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        defeatBoss(token, email, 3);

        assertThat(puzzleCount(userId, today)).isEqualTo(3);

        // Every objective is measured against the counter for its own metric, so
        // the boss stage's three puzzles are exactly what a puzzle objective
        // sees. The set drawn for a day is three of the nine authored objectives,
        // so the assertion is stated over the whole set rather than over one
        // objective that may not be today's.
        for (DailyChallengeView view : dailyChallenges.todayFor(userId)) {
            long measured = counterValue(userId, today, view.requirementType());
            assertThat(view.progress())
                    .as("progress of %s", view.code())
                    .isEqualTo(Math.min(measured, view.requirement()));
            assertThat(view.completed())
                    .as("completion of %s", view.code())
                    .isEqualTo(measured >= view.requirement());
        }

        // The same numbers through the endpoint the player actually reads.
        JsonNode daily = getData(token, DAILY);
        assertThat(daily.path("date").asText())
                .as("the day is the server's business date")
                .isEqualTo(today.toString());
        for (JsonNode challenge : daily.path("challenges")) {
            DailyMetric metric = DailyMetric.valueOf(challenge.path("requirementType").asText());
            long measured = counterValue(userId, today, metric);
            assertThat(challenge.path("progress").asLong())
                    .as("progress of %s", challenge.path("code").asText())
                    .isEqualTo(Math.min(measured, challenge.path("requirement").asLong()));
        }
    }

    @Test
    @DisplayName("a puzzle objective is completed by a boss fight that reaches its requirement")
    void puzzleObjectiveCompletesOnTheCount() throws Exception {
        String email = "bpm_complete@example.com";
        String token = signInNewPlayer("bpm_complete", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        defeatBoss(token, email, 3);

        // The largest puzzle objective in the catalogue asks for three, which is
        // exactly how many stages THE_FIREWALL has, so any puzzle objective drawn
        // for today is satisfied by this fight.
        List<DailyChallengeView> todays = dailyChallenges.todayFor(userId);
        for (DailyChallengeView view : todays) {
            if (view.requirementType() != DailyMetric.PUZZLES_SOLVED) {
                continue;
            }
            assertThat(view.requirement())
                    .as("a boss fight of three stages satisfies any puzzle objective")
                    .isLessThanOrEqualTo(3);
            assertThat(view.completed())
                    .as("puzzle objective %s must be completed by the count", view.code())
                    .isTrue();
            assertThat(view.progress()).isEqualTo(view.requirement());
        }
    }

    // -----------------------------------------------------------------
    // B. An incorrect answer does not increment.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("a wrong answer counts nothing and pays nothing")
    void wrongAnswerCountsNothing() throws Exception {
        String email = "bpm_wrong@example.com";
        String token = signInNewPlayer("bpm_wrong", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        long coinsBefore = profileOf(email).getCoins();
        long xpBefore = profileOf(email).getExperience();

        startBoss(token, bossId("THE_FIREWALL"));
        JsonNode state = submitBossStage(token, email, "definitely-not-the-answer");

        assertThat(state.path("status").asText()).isEqualTo("DEFEATED");
        assertThat(stagePuzzle(email, 1).getStatus())
                .as("the rejected stage is not a solved puzzle")
                .isEqualTo(PuzzleAttemptStatus.FAILED);
        assertThat(puzzleCount(userId, today))
                .as("a rejected submission is not a solved puzzle")
                .isZero();
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsBefore);
        assertThat(profileOf(email).getExperience()).isEqualTo(xpBefore);
    }

    // -----------------------------------------------------------------
    // C. A sequential duplicate counts once.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("the same correct answer submitted twice counts one puzzle")
    void sequentialDuplicateCountsOnce() throws Exception {
        String email = "bpm_repeat@example.com";
        String token = signInNewPlayer("bpm_repeat", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID puzzleId = livePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        MvcResult first = submitStagePuzzle(token, puzzleId, answer);
        assertThat(first.getResponse().getStatus()).isEqualTo(200);

        MvcResult second = submitStagePuzzle(token, puzzleId, answer);

        // The stage is behind the encounter now, so the replay is refused the
        // same way any other stale submission is. The repository's answer for a
        // stage that has been left behind is a 404, and that is what it says.
        assertThat(second.getResponse().getStatus()).isEqualTo(404);

        assertThat(puzzleCount(userId, today))
                .as("the replay must not count a second puzzle")
                .isEqualTo(1);

        // The stage was consumed once: the encounter moved one stage and took
        // one stage's damage.
        JsonNode encounter = currentEncounter(token);
        assertThat(encounter.path("currentStage").asInt()).isEqualTo(2);
        assertThat(encounter.path("bossIntegrity").asInt()).isEqualTo(80);
    }

    // -----------------------------------------------------------------
    // D. A concurrent duplicate counts once.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("two concurrent submissions of the same stage count one puzzle")
    void concurrentDuplicateCountsOnce() throws Exception {
        String email = "bpm_race@example.com";
        String token = signInNewPlayer("bpm_race", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID puzzleId = livePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        long coinsBefore = profileOf(email).getCoins();
        long xpBefore = profileOf(email).getExperience();

        List<Integer> statuses = runTogether(
                () -> submitStagePuzzle(token, puzzleId, answer).getResponse().getStatus(),
                () -> submitStagePuzzle(token, puzzleId, answer).getResponse().getStatus());

        assertThat(statuses).filteredOn(status -> status == 200).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 404).hasSize(1);
        assertThat(statuses).doesNotContain(500);

        assertThat(puzzleCount(userId, today))
                .as("only the request that won the transition may count")
                .isEqualTo(1);

        // One stage consumed, one stage's damage. The loser's request changed
        // nothing at all.
        JsonNode encounter = currentEncounter(token);
        assertThat(encounter.path("currentStage").asInt()).isEqualTo(2);
        assertThat(encounter.path("bossIntegrity").asInt()).isEqualTo(80);

        // A stage that is not the last one pays nothing, so a double payment
        // would show up here as a balance that moved.
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsBefore);
        assertThat(profileOf(email).getExperience()).isEqualTo(xpBefore);
    }

    // -----------------------------------------------------------------
    // E. A retry after the first request committed.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("a retry after the fight was won counts nothing more")
    void retryAfterCommitCountsNothing() throws Exception {
        String email = "bpm_retry@example.com";
        String token = signInNewPlayer("bpm_retry", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        submitBossStage(token, email, correctBossAnswer(token, email));
        submitBossStage(token, email, correctBossAnswer(token, email));

        UUID finalPuzzle = lastStagePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        MvcResult win = submitStagePuzzle(token, finalPuzzle, answer);
        assertThat(win.getResponse().getStatus()).isEqualTo(200);
        assertThat(puzzleCount(userId, today)).isEqualTo(3);

        long coinsAfterWin = profileOf(email).getCoins();
        long xpAfterWin = profileOf(email).getExperience();

        // The response never reached the client, so it sends the same request
        // again. The fight is over; there is nothing left to solve.
        MvcResult retry = submitStagePuzzle(token, finalPuzzle, answer);

        assertThat(retry.getResponse().getStatus()).isEqualTo(404);
        assertThat(puzzleCount(userId, today))
                .as("the retry must not count a fourth puzzle")
                .isEqualTo(3);
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsAfterWin);
        assertThat(profileOf(email).getExperience()).isEqualTo(xpAfterWin);
        assertThat(bossEncounterRepository.findByUserId(userId))
                .filteredOn(row -> row.getStatus() == EncounterStatus.VICTORY)
                .as("one fight, one victory")
                .hasSize(1);
    }

    // -----------------------------------------------------------------
    // F. An ineligible stage or a finished encounter counts nothing.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("a submission against a finished encounter counts nothing")
    void submissionAgainstFinishedEncounterCountsNothing() throws Exception {
        String email = "bpm_finished@example.com";
        String token = signInNewPlayer("bpm_finished", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        defeatBoss(token, email, 3);
        assertThat(puzzleCount(userId, today)).isEqualTo(3);

        long coinsAfterWin = profileOf(email).getCoins();
        long xpAfterWin = profileOf(email).getExperience();

        MvcResult replay = submitStagePuzzle(token, lastStagePuzzleId(email), "anything");

        assertThat(replay.getResponse().getStatus()).isEqualTo(404);
        assertThat(puzzleCount(userId, today))
                .as("a finished encounter has nothing left to count")
                .isEqualTo(3);
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsAfterWin);
        assertThat(profileOf(email).getExperience()).isEqualTo(xpAfterWin);
    }

    @Test
    @DisplayName("a submission against a lapsed encounter counts nothing")
    void submissionAgainstLapsedEncounterCountsNothing() throws Exception {
        String email = "bpm_lapsed@example.com";
        String token = signInNewPlayer("bpm_lapsed", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID puzzleId = livePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        // The encounter's window closes while the answer is on the wire.
        expireEncounterWindow(email);

        JsonNode state = submitBossStage(token, email, answer);

        assertThat(state.path("status").asText()).isEqualTo("EXPIRED");
        assertThat(stagePuzzle(email, 1).getStatus())
                .as("an expired stage is not a solved puzzle")
                .isEqualTo(PuzzleAttemptStatus.EXPIRED);
        assertThat(puzzleCount(userId, today))
                .as("an expired stage is not a solved puzzle")
                .isZero();
    }

    @Test
    @DisplayName("a submission for a stage the encounter has left counts nothing")
    void submissionForStaleStageCountsNothing() throws Exception {
        String email = "bpm_stale@example.com";
        String token = signInNewPlayer("bpm_stale", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID stageOne = livePuzzleId(email);
        submitBossStage(token, email, correctBossAnswer(token, email));
        assertThat(puzzleCount(userId, today)).isEqualTo(1);

        // The encounter is on stage two now. Stage one's puzzle is spent, and so
        // is the stage it belonged to.
        MvcResult stale = submitStagePuzzle(token, stageOne, "anything");

        assertThat(stale.getResponse().getStatus()).isEqualTo(404);
        assertThat(puzzleCount(userId, today))
                .as("a stage the encounter has left counts nothing")
                .isEqualTo(1);
    }

    // -----------------------------------------------------------------
    // G. The count is filed under the business date.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("the count is filed under the business date, not the client's")
    void countIsFiledUnderTheBusinessDate() throws Exception {
        String email = "bpm_date@example.com";
        String token = signInNewPlayer("bpm_date", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);

        startBoss(token, bossId("THE_FIREWALL"));
        submitBossStage(token, email, correctBossAnswer(token, email));

        LocalDate today = dailyChallenges.businessDate();
        PlayerDailyCounter counter = counters
                .findByUserIdAndBusinessDateAndMetric(userId, today, DailyMetric.PUZZLES_SOLVED)
                .orElseThrow(() -> new AssertionError("no counter for the business date"));

        assertThat(counter.getBusinessDate())
                .as("the counter belongs to the business date")
                .isEqualTo(today);
        assertThat(counter.getUserId()).isEqualTo(userId);
        assertThat(counter.getValue()).isEqualTo(1);

        // And it is the only date that moved.
        assertThat(counters.findByUserIdAndBusinessDate(userId, today)).hasSize(1);
    }

    // -----------------------------------------------------------------
    // H. The mission path is untouched.
    // -----------------------------------------------------------------

    @Test
    @DisplayName("a mission puzzle still counts exactly one puzzle, and a replay still counts none")
    void missionPuzzleCountUnchanged() throws Exception {
        String email = "bpm_mission@example.com";
        String token = signInNewPlayer("bpm_mission", email);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();
        UUID missionId = missionId("RECON_PERIMETER");

        completeMissionThroughPuzzle(token, missionId, email);

        assertThat(puzzleCount(userId, today))
                .as("a mission's puzzle is one puzzle, as it always was")
                .isEqualTo(1);

        // The same submission again: the mission is finished, so the puzzle
        // cannot be answered twice and nothing is counted twice.
        PuzzleAttempt puzzle = latestPuzzle(email, missionId);
        MvcResult replay = mockMvc.perform(
                        authPost("/api/v1/player/missions/" + missionId + "/puzzle/submit", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new PuzzlePayload(puzzle.getPuzzleId(),
                                                correctAnswerFor(puzzle)))))
                .andReturn();

        assertThat(replay.getResponse().getStatus()).isEqualTo(200);
        assertThat(puzzleCount(userId, today))
                .as("a replayed mission submission must not count a second puzzle")
                .isEqualTo(1);
    }

    @Test
    @DisplayName("a mission and a boss stage both count, and each counts once")
    void missionAndBossBothCount() throws Exception {
        String email = "bpm_both@example.com";
        String token = signInNewPlayer("bpm_both", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);
        assertThat(puzzleCount(userId, today)).isEqualTo(1);

        startBoss(token, bossId("THE_FIREWALL"));
        submitBossStage(token, email, correctBossAnswer(token, email));
        assertThat(puzzleCount(userId, today))
                .as("the two paths add up, and neither one is counted twice")
                .isEqualTo(2);
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    /** The daily total for solved puzzles, zero when the player has none. */
    private long puzzleCount(UUID userId, LocalDate date) {
        return counterValue(userId, date, DailyMetric.PUZZLES_SOLVED);
    }

    private long counterValue(UUID userId, LocalDate date, DailyMetric metric) {
        return counters.findByUserIdAndBusinessDateAndMetric(userId, date, metric)
                .map(PlayerDailyCounter::getValue)
                .orElse(0L);
    }

    /** The puzzle of the encounter's current stage. */
    private UUID livePuzzleId(String email) {
        UUID userId = userIdOf(email);
        BossEncounter encounter = bossEncounterRepository
                .findByUserIdAndStatus(userId, EncounterStatus.ACTIVE)
                .orElseThrow(() -> new AssertionError("no active boss encounter"));
        return puzzleRepository
                .findByBossEncounterIdAndAttemptNumber(encounter.getId(), encounter.getCurrentStage())
                .orElseThrow(() -> new AssertionError("no live puzzle for the current stage"))
                .getPuzzleId();
    }

    /** The puzzle of the encounter's last stage. */
    private UUID lastStagePuzzleId(String email) {
        List<PuzzleAttempt> issued = stagePuzzles(email);
        return issued.get(issued.size() - 1).getPuzzleId();
    }

    /** The puzzle issued for one stage of the player's most recent encounter. */
    private PuzzleAttempt stagePuzzle(String email, int stageNumber) {
        return stagePuzzles(email).stream()
                .filter(puzzle -> puzzle.getAttemptNumber() == stageNumber)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no puzzle for stage " + stageNumber));
    }

    private List<PuzzleAttempt> stagePuzzles(String email) {
        BossEncounter encounter = bossEncounterRepository
                .findFirstByUserIdOrderByCreatedAtDesc(userIdOf(email))
                .orElseThrow(() -> new AssertionError("no boss encounter"));
        return puzzleRepository.findByBossEncounterIdOrderByAttemptNumberAsc(encounter.getId());
    }

    /** Submits to a named puzzle without asserting the status. */
    private MvcResult submitStagePuzzle(String token, UUID puzzleId, String answer) throws Exception {
        return mockMvc.perform(
                        authPost("/api/v1/player/boss/encounter/stage/submit", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new BossPayload(puzzleId, answer))))
                .andReturn();
    }

    /** Runs both calls at once and returns their statuses. */
    private List<Integer> runTogether(Callable<Integer> first, Callable<Integer> second) throws Exception {
        executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        Future<Integer> a = executor.submit(awaited(ready, go, first));
        Future<Integer> b = executor.submit(awaited(ready, go, second));

        assertThat(ready.await(10, TimeUnit.SECONDS)).as("both threads should start").isTrue();
        go.countDown();

        return List.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS));
    }

    private <T> Callable<T> awaited(CountDownLatch ready, CountDownLatch go, Callable<T> call) {
        return () -> {
            ready.countDown();
            go.await();
            return call.call();
        };
    }
}
