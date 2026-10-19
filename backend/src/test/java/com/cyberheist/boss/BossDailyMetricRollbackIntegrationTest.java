package com.cyberheist.boss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.daily.DailyChallengeService;
import com.cyberheist.daily.DailyMetric;
import com.cyberheist.daily.PlayerDailyCounterRepository;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MvcResult;

/**
 * The stage and the count it produces are one fact, not two.
 *
 * <p>Accepting a boss stage and crediting the daily puzzle total happen in one
 * transaction, so they commit or roll back together. This suite forces the second
 * half to fail after the first half has already been written, and then checks
 * that the database holds neither of them: no solved stage, no count, and an
 * encounter still standing on the stage it was on.
 *
 * <p>The failure is injected into the daily counter service rather than into a
 * mock of the milestone service, so the real write happens and is then abandoned.
 * A test that stubbed the whole milestone path out would prove nothing about the
 * transaction.
 */
class BossDailyMetricRollbackIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private PlayerDailyCounterRepository counters;

    /**
     * A spy rather than a mock, so every other method keeps its real behaviour
     * and only the one call this suite is about is replaced.
     */
    @MockitoSpyBean
    private DailyChallengeService dailyChallenges;

    @Test
    @DisplayName("a failure while crediting the daily total rolls the stage back with it")
    void milestoneFailureRollsBackTheStage() throws Exception {
        String email = "bpm_rollback@example.com";
        String token = signInNewPlayer("bpm_rollback", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID puzzleId = livePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        // The counter is written for real, and then the update fails. The write
        // is inside the same transaction as the stage, so it is the transaction
        // that has to undo both.
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("the daily total could not be credited");
        }).when(dailyChallenges).recordEvent(any(UUID.class), eq(DailyMetric.PUZZLES_SOLVED), anyLong());

        MvcResult result = submitStagePuzzle(token, puzzleId, answer);

        assertThat(result.getResponse().getStatus())
                .as("the failure is not swallowed: the request fails")
                .isEqualTo(500);

        // The stage was not accepted.
        assertThat(stagePuzzle(email, 1).getStatus())
                .as("a stage that was not credited is not a solved stage")
                .isEqualTo(PuzzleAttemptStatus.ACTIVE);

        // And the count was not left behind.
        assertThat(counters.findByUserIdAndBusinessDateAndMetric(userId, today, DailyMetric.PUZZLES_SOLVED))
                .as("the rolled-back count must leave no row behind")
                .isEmpty();
        assertThat(counters.findByUserIdAndBusinessDate(userId, today)).isEmpty();

        // The encounter is untouched: still open, still on the first stage, with
        // no damage taken.
        JsonNode encounter = currentEncounter(token);
        assertThat(encounter.path("status").asText()).isEqualTo("ACTIVE");
        assertThat(encounter.path("currentStage").asInt()).isEqualTo(1);
        assertThat(encounter.path("bossIntegrity").asInt()).isEqualTo(100);
    }

    @Test
    @DisplayName("the same stage can be answered again once the failure is gone")
    void stageIsAnswerableAgainAfterRollback() throws Exception {
        String email = "bpm_rollback2@example.com";
        String token = signInNewPlayer("bpm_rollback2", email);
        levelUpTo(email, 6);
        UUID userId = userIdOf(email);
        LocalDate today = dailyChallenges.businessDate();

        startBoss(token, bossId("THE_FIREWALL"));
        UUID puzzleId = livePuzzleId(email);
        String answer = correctBossAnswer(token, email);

        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw new IllegalStateException("the daily total could not be credited");
        }).when(dailyChallenges).recordEvent(any(UUID.class), eq(DailyMetric.PUZZLES_SOLVED), anyLong());

        submitStagePuzzle(token, puzzleId, answer);
        assertThat(stagePuzzle(email, 1).getStatus()).isEqualTo(PuzzleAttemptStatus.ACTIVE);

        // The service behaves again, so the same stage is still open to be
        // answered - and that answer is the one that counts.
        org.mockito.Mockito.reset(dailyChallenges);

        MvcResult retried = submitStagePuzzle(token, puzzleId, answer);

        assertThat(retried.getResponse().getStatus()).isEqualTo(200);
        assertThat(stagePuzzle(email, 1).getStatus()).isEqualTo(PuzzleAttemptStatus.SUCCEEDED);
        assertThat(counters.findByUserIdAndBusinessDateAndMetric(userId, today, DailyMetric.PUZZLES_SOLVED)
                .orElseThrow(() -> new AssertionError("no counter for the business date"))
                .getValue())
                .as("the count is written once, by the request that was allowed to finish")
                .isEqualTo(1);
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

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

    /** The puzzle issued for one stage of the player's most recent encounter. */
    private PuzzleAttempt stagePuzzle(String email, int stageNumber) {
        BossEncounter encounter = bossEncounterRepository
                .findFirstByUserIdOrderByCreatedAtDesc(userIdOf(email))
                .orElseThrow(() -> new AssertionError("no boss encounter"));
        List<PuzzleAttempt> issued = puzzleRepository
                .findByBossEncounterIdOrderByAttemptNumberAsc(encounter.getId());
        return issued.stream()
                .filter(puzzle -> puzzle.getAttemptNumber() == stageNumber)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no puzzle for stage " + stageNumber));
    }

    /** Submits to a named puzzle without asserting the status. */
    private MvcResult submitStagePuzzle(String token, UUID puzzleId, String answer) throws Exception {
        return mockMvc.perform(
                        authPost("/api/v1/player/boss/encounter/stage/submit", token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new BossPayload(puzzleId, answer))))
                .andReturn();
    }
}
