package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.player.PlayerProfile;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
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
import org.springframework.test.web.servlet.MvcResult;

/**
 * Concurrent evaluations.
 *
 * <p>Two reads arriving together can each trigger the same milestone. The
 * guarantee that must hold is not "both succeed" but "the player is paid once":
 * whichever request loses the race must not add a second payout. The payout is
 * reconstructed from the authoritative rows with {@code milestoneXpFor} /
 * {@code milestoneCoinsFor}, so a double payment would show up as a balance larger
 * than the recorded rows predict - the exact failure this test exists to catch.
 *
 * <p>A losing request may be answered with 409 (the unique constraint fired) rather
 * than 200; what must never happen is a 500 or a doubled balance.
 */
class MilestoneConcurrencyIntegrationTest extends IntegrationTestSupport {

    private static final String CATALOGUE = "/api/v1/player/achievements";
    private static final String DAILY = "/api/v1/player/daily";

    @Autowired
    private DailyChallengeService dailyChallenges;

    @Autowired
    private PlayerStreakRepository streaks;

    private ExecutorService executor;

    @AfterEach
    void shutdown() throws Exception {
        if (executor != null) {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("two simultaneous evaluations pay a streak milestone once")
    void concurrentStreakMilestonePaysOnce() throws Exception {
        String email = "conc_streak@example.com";
        String token = signInNewPlayer("conc_streak", email);
        UUID userId = userIdOf(email);

        // Establish the account, then place it one day short of the three-day mark.
        getData(token, CATALOGUE);
        stageStreak(email, 2, 2, 1);

        PlayerProfile before = profileOf(email);
        long predictedCoinsBefore = milestoneCoinsFor(email);
        long predictedXpBefore = milestoneXpFor(email);

        List<Integer> statuses = runTogether(
                () -> evaluate(token),
                () -> evaluate(token));

        assertThat(statuses).doesNotContain(500);
        assertThat(statuses).contains(200);

        assertThat(streakMilestoneAwardRepository.findByUserIdOrderByMilestoneDaysAsc(userId))
                .filteredOn(row -> row.getMilestoneDays() == 3)
                .as("the three-day milestone must be awarded exactly once")
                .hasSize(1);

        // The delta is measured against the milestones that were already banked
        // before the race, so an earlier achievement is not mistaken for the payout.
        PlayerProfile after = profileOf(email);
        assertThat(after.getCoins() - before.getCoins())
                .as("the streak milestone must be credited, exactly once")
                .isEqualTo(milestoneCoinsFor(email) - predictedCoinsBefore);
        assertThat(after.getExperience() - before.getExperience())
                .isEqualTo(milestoneXpFor(email) - predictedXpBefore);
    }

    @Test
    @DisplayName("two simultaneous evaluations complete a daily objective once")
    void concurrentDailyEvaluationPaysOnce() throws Exception {
        String email = "conc_daily@example.com";
        String token = signInNewPlayer("conc_daily", email);
        UUID userId = userIdOf(email);

        // Establish the account (so the streak row exists and cannot itself race),
        // then credit every metric today's set asks for.
        getData(token, CATALOGUE);
        var todays = dailyChallenges.todayFor(userId);
        for (DailyChallengeView view : todays) {
            dailyChallenges.recordEvent(userId, view.requirementType(), view.requirement());
        }

        PlayerProfile before = profileOf(email);
        long predictedCoinsBefore = milestoneCoinsFor(email);
        long predictedXpBefore = milestoneXpFor(email);

        List<Integer> statuses = runTogether(
                () -> evaluate(token),
                () -> evaluate(token));

        assertThat(statuses).doesNotContain(500);
        assertThat(statuses).contains(200);

        // One tier-0 progress row per objective, each completed once.
        // (Completing tier 0 also opens prestige tier 1 rows, Phase 37 -
        // exactly one row per objective per tier, never a duplicate.)
        List<DailyChallengeProgress> rows = dailyChallengeProgressRepository.findByUserId(userId);
        assertThat(rows.stream().filter(row -> row.getPrestigeLevel() == 0))
                .hasSize(todays.size());
        assertThat(rows.stream().filter(row -> row.getPrestigeLevel() == 0))
                .allSatisfy(row -> assertThat(row.isCompleted()).isTrue());

        PlayerProfile after = profileOf(email);
        assertThat(after.getCoins() - before.getCoins())
                .as("daily rewards must not be paid twice")
                .isEqualTo(milestoneCoinsFor(email) - predictedCoinsBefore);
        assertThat(after.getExperience() - before.getExperience())
                .isEqualTo(milestoneXpFor(email) - predictedXpBefore);
    }

    /** Fires an authenticated evaluate and returns the HTTP status. */
    private int evaluate(String token) throws Exception {
        MvcResult result = mockMvc.perform(authPost(DAILY + "/evaluate", token)).andReturn();
        return result.getResponse().getStatus();
    }

    private void stageStreak(String email, int current, int longest, int lastActivityDaysAgo) {
        UUID userId = userIdOf(email);
        PlayerStreak streak = streaks.findByUserId(userId).orElseThrow();
        streak.forceStreak(current, longest, Instant.now());
        streak.rewindLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(lastActivityDaysAgo));
        streaks.saveAndFlush(streak);
    }

    private List<Integer> runTogether(Callable<Integer> first, Callable<Integer> second)
            throws Exception {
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
