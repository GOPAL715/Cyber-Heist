package com.cyberheist.achievement;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.MilestoneUnlock;
import com.cyberheist.player.PlayerProfile;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Concurrent achievement evaluations.
 *
 * <p>Reading the gallery evaluates the whole catalogue, so two reads arriving
 * together can each try to unlock the same milestone. The guarantee is not that
 * both succeed unchanged but that the player is paid once: the profile lock
 * serialises the evaluations, and the loser re-reads the row the winner
 * committed, finds it unlocked, and pays nothing.
 *
 * <p>The balance is compared with the payout reconstructed from the unlocked
 * rows rather than with a hard-coded reward, so a second payment would show up
 * as a delta larger than the recorded milestones predict - the exact failure
 * this test exists to catch.
 */
class AchievementConcurrencyIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private AchievementService achievements;

    private ExecutorService executor;

    @AfterEach
    void shutdown() throws Exception {
        if (executor != null) {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("two simultaneous evaluations unlock and pay each milestone once")
    void concurrentEvaluationsUnlockAndPayOnce() throws Exception {
        String email = "conc_achievement@example.com";
        signInNewPlayer("conc_achievement", email);
        UUID userId = userIdOf(email);

        List<String> unlockedBefore = unlockedCodes(userId);

        // Reaching the threshold alone unlocks nothing; the evaluation under test
        // is what crosses the line, so both threads have real work to do.
        levelUpTo(email, 5);

        PlayerProfile before = profileOf(email);
        long milestoneXpBefore = milestoneXpFor(email);
        long milestoneCoinsBefore = milestoneCoinsFor(email);

        List<List<MilestoneUnlock>> evaluations = runTogether(
                () -> achievements.evaluate(userId, null),
                () -> achievements.evaluate(userId, null));

        List<MilestoneUnlock> paid = evaluations.stream().flatMap(List::stream).toList();
        List<String> paidCodes = paid.stream().map(MilestoneUnlock::code).toList();

        assertThat(paidCodes)
                .as("level five should earn the rising-hacker milestone")
                .contains("RISING_HACKER");
        assertThat(paidCodes)
                .as("only the evaluation that crossed the line may report the unlock")
                .doesNotHaveDuplicates();

        // The rows the race left behind are exactly the ones it reported, on top
        // of whatever the account had already earned.
        assertThat(unlockedCodes(userId))
                .containsExactlyInAnyOrderElementsOf(
                        Stream.concat(unlockedBefore.stream(), paidCodes.stream()).toList());

        PlayerProfile after = profileOf(email);
        assertThat(after.getExperience() - before.getExperience())
                .as("the XP delta must equal the rows' predicted payout, not twice it")
                .isEqualTo(milestoneXpFor(email) - milestoneXpBefore);
        assertThat(after.getCoins() - before.getCoins())
                .as("the coin delta must equal the rows' predicted payout, not twice it")
                .isEqualTo(milestoneCoinsFor(email) - milestoneCoinsBefore);
    }

    /** Codes of the achievements this account has unlocked, read from the rows. */
    private List<String> unlockedCodes(UUID userId) {
        return playerAchievementRepository.findByUserId(userId).stream()
                .filter(PlayerAchievement::isUnlocked)
                .map(row -> achievementRepository.findById(row.getAchievementId())
                        .orElseThrow()
                        .getCode())
                .toList();
    }

    private <T> List<T> runTogether(Callable<T> first, Callable<T> second) throws Exception {
        executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        Future<T> a = executor.submit(awaited(ready, go, first));
        Future<T> b = executor.submit(awaited(ready, go, second));

        assertThat(ready.await(10, TimeUnit.SECONDS)).as("both threads should start").isTrue();
        go.countDown();

        // Generous waits: the loser legitimately queues on the winner's
        // whole evaluation (test H2 now allows a 10s lock wait, Phase 119).
        return List.of(a.get(60, TimeUnit.SECONDS), b.get(60, TimeUnit.SECONDS));
    }

    private <T> Callable<T> awaited(CountDownLatch ready, CountDownLatch go, Callable<T> call) {
        return () -> {
            ready.countDown();
            go.await();
            return call.call();
        };
    }
}
