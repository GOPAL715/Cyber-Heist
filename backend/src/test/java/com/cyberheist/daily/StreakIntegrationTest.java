package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.MilestoneRewardService;
import com.cyberheist.reward.Reward;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Activity streaks and the milestones attached to them.
 *
 * <p>Streaks count business days: activity on the day after the last one extends
 * it, a gap restarts it at one, and the same day does nothing - so reloading a page
 * cannot inflate it. Milestones are lifetime awards: crossing seven days twice pays
 * once.
 *
 * <p>Because real days cannot be waited out in a test, the streak row is staged
 * directly. The update logic itself ({@link PlayerStreak#recordActivity}) is a pure
 * function of "what was last seen" and "what is today", so staging the row exercises
 * the same branches production does.
 */
class StreakIntegrationTest extends IntegrationTestSupport {

    private static final String CATALOGUE = "/api/v1/player/achievements";
    private static final String DAILY = "/api/v1/player/daily";

    @Autowired
    private PlayerStreakRepository streaks;

    @Autowired
    private StreakMilestoneAwardRepository streakMilestoneAwardRepository;

    @Autowired
    private MilestoneRewardService milestoneRewardService;

    @Test
    @DisplayName("the first activity starts the streak at one and the same day is a no-op")
    void startsAtOneAndIsIdempotentWithinADay() throws Exception {
        String email = "streak_one@example.com";
        String token = signInNewPlayer("streak_one", email);

        getData(token, CATALOGUE);
        getData(token, CATALOGUE);

        PlayerStreak streak = streaks.findByUserId(userIdOf(email)).orElseThrow();
        assertThat(streak.getCurrentStreak()).isEqualTo(1);
        assertThat(streak.getLongestStreak()).isEqualTo(1);
    }

    @Test
    @DisplayName("the day after extends the streak")
    void consecutiveDayExtends() throws Exception {
        String email = "streak_advance@example.com";
        String token = signInNewPlayer("streak_advance", email);
        getData(token, CATALOGUE);
        stageStreak(email, 1, 1, 1);

        getData(token, CATALOGUE);

        assertThat(streaks.findByUserId(userIdOf(email)).orElseThrow().getCurrentStreak())
                .isEqualTo(2);
    }

    @Test
    @DisplayName("a missed day restarts the streak at one but keeps the record")
    void gapRestartsButKeepsTheRecord() throws Exception {
        String email = "streak_gap@example.com";
        String token = signInNewPlayer("streak_gap", email);
        getData(token, CATALOGUE);
        stageStreak(email, 5, 5, 3);

        getData(token, CATALOGUE);

        PlayerStreak streak = streaks.findByUserId(userIdOf(email)).orElseThrow();
        assertThat(streak.getCurrentStreak()).isEqualTo(1);
        assertThat(streak.getLongestStreak()).isEqualTo(5);
    }

    @Test
    @DisplayName("reaching three days pays the streak milestone exactly once")
    void threeDayMilestonePaysOnce() throws Exception {
        String email = "streak_three@example.com";
        String token = signInNewPlayer("streak_three", email);
        getData(token, CATALOGUE);
        stageStreak(email, 2, 2, 1);

        long coinsBefore = profileOf(email).getCoins();
        long xpBefore = profileOf(email).getExperience();

        getData(token, CATALOGUE);

        UUID userId = userIdOf(email);
        assertThat(streaks.findByUserId(userId).orElseThrow().getCurrentStreak()).isEqualTo(3);
        assertThat(streakMilestoneAwardRepository.existsByUserIdAndMilestoneDays(userId, 3)).isTrue();

        // The recorded award is the post-bonus figure that was actually paid.
        Reward expected = milestoneRewardService.preview(userId, new Reward(0, 25));
        StreakMilestoneAward award = award(userId, 3);
        assertThat(award.getXpAwarded()).isEqualTo(expected.experience());
        assertThat(award.getCoinAwarded()).isEqualTo(expected.coins());

        // And the balance really moved by it: the milestone is credited, not merely
        // recorded. This is the regression guard for a streak-only payout that the
        // achievement and daily paths would otherwise have had to persist for it.
        assertThat(profileOf(email).getCoins() - coinsBefore).isEqualTo(expected.coins());
        assertThat(profileOf(email).getExperience() - xpBefore).isEqualTo(expected.experience());

        long coinsAfter = profileOf(email).getCoins();
        getData(token, CATALOGUE);
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsAfter);
        assertThat(streakMilestoneAwardRepository.findByUserIdOrderByMilestoneDaysAsc(userId))
                .filteredOn(row -> row.getMilestoneDays() == 3)
                .hasSize(1);
    }

    @Test
    @DisplayName("a milestone is a lifetime award, not a per-streak one")
    void milestoneIsLifetime() throws Exception {
        String email = "streak_lifetime@example.com";
        String token = signInNewPlayer("streak_lifetime", email);
        UUID userId = userIdOf(email);
        getData(token, CATALOGUE);

        // Reach seven the first time; crossing three on the way also pays three.
        stageStreak(email, 6, 6, 1);
        getData(token, CATALOGUE);
        assertThat(streakMilestoneAwardRepository.existsByUserIdAndMilestoneDays(userId, 7)).isTrue();

        long coinsAfterFirstCrossing = profileOf(email).getCoins();

        // Break the streak, then rebuild it all the way back to seven.
        stageStreak(email, 6, 7, 3);
        getData(token, CATALOGUE);
        assertThat(streaks.findByUserId(userId).orElseThrow().getCurrentStreak()).isEqualTo(1);

        stageStreak(email, 6, 7, 1);
        getData(token, CATALOGUE);
        assertThat(streaks.findByUserId(userId).orElseThrow().getCurrentStreak()).isEqualTo(7);

        // Seven was already paid for this account and must not pay again.
        assertThat(streakMilestoneAwardRepository.findByUserIdOrderByMilestoneDaysAsc(userId))
                .filteredOn(row -> row.getMilestoneDays() == 7)
                .hasSize(1);
        assertThat(profileOf(email).getCoins()).isEqualTo(coinsAfterFirstCrossing);
    }

    @Test
    @DisplayName("the daily page reports the streak and the milestone ladder from the server")
    void reportsStreakAndLadder() throws Exception {
        String email = "streak_view@example.com";
        String token = signInNewPlayer("streak_view", email);
        getData(token, CATALOGUE);

        JsonNode streak = getData(token, DAILY).path("streak");

        assertThat(streak.path("current").asInt()).isEqualTo(1);
        assertThat(streak.path("longest").asInt()).isEqualTo(1);

        JsonNode milestones = streak.path("milestones");
        assertThat(milestones).hasSize(3);
        assertThat(milestones.get(0).path("days").asInt()).isEqualTo(3);
        assertThat(milestones.get(1).path("days").asInt()).isEqualTo(7);
        assertThat(milestones.get(2).path("days").asInt()).isEqualTo(14);
        assertThat(streak.path("nextMilestoneDays").asInt()).isEqualTo(3);
    }

    private StreakMilestoneAward award(UUID userId, int days) {
        return streakMilestoneAwardRepository.findByUserIdOrderByMilestoneDaysAsc(userId).stream()
                .filter(row -> row.getMilestoneDays() == days)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no " + days + "-day award"));
    }

    /**
     * Forces a streak's state so a boundary can be crossed without waiting days.
     *
     * <p>{@code lastActivityDaysAgo} of 1 means the player was last active
     * yesterday, so the next recorded activity extends the streak; a larger number
     * simulates a gap.
     */
    private void stageStreak(String email, int current, int longest, int lastActivityDaysAgo) {
        UUID userId = userIdOf(email);
        PlayerStreak streak = streaks.findByUserId(userId)
                .orElseThrow(() -> new AssertionError("streak row should exist after first activity"));
        streak.forceStreak(current, longest, Instant.now());
        streak.rewindLastActivityDate(LocalDate.now(ZoneOffset.UTC).minusDays(lastActivityDaysAgo));
        streaks.saveAndFlush(streak);
    }
}
