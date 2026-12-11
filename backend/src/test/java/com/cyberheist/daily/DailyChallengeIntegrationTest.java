package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.GameProperties;
import com.cyberheist.player.PlayerProfile;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Today's objectives.
 *
 * <p>The day is materialised lazily and frozen, the same three objectives go to
 * every player, progress only ever comes from the server's own counters, and an
 * objective pays exactly once no matter how often it is evaluated. The endpoint
 * that mutates takes no body, so there is nowhere for a client to state what it has
 * done.
 */
class DailyChallengeIntegrationTest extends IntegrationTestSupport {

    private static final String DAILY = "/api/v1/player/daily";

    @Autowired
    private DailyChallengeService dailyChallenges;

    @Autowired
    private PlayerDailyCounterRepository counters;

    @Autowired
    private DailyChallengeProgressRepository progressRows;

    @Autowired
    private GameProperties gameProperties;

    @Test
    @DisplayName("today's set is the same for every player and distinct within the day")
    void todayIsSharedAndDistinct() throws Exception {
        String firstToken = signInNewPlayer("daily_a", "daily_a@example.com");
        String secondToken = signInNewPlayer("daily_b", "daily_b@example.com");

        JsonNode overview = getData(firstToken, DAILY);
        JsonNode challenges = overview.path("challenges");

        assertThat(challenges).hasSize(gameProperties.challengesPerDay());
        assertThat(overview.path("date").asText())
                .isEqualTo(dailyChallenges.businessDate().toString());

        Set<String> codes = codesOf(challenges);
        assertThat(codes).as("no objective may appear twice in a day").hasSize(challenges.size());

        // The second player, asking independently, is served the same frozen set.
        assertThat(codesOf(getData(secondToken, DAILY).path("challenges"))).isEqualTo(codes);
    }

    @Test
    @DisplayName("a solved mission credits the real daily counters")
    void missionEventFeedsCounters() throws Exception {
        String email = "daily_events@example.com";
        String token = signInNewPlayer("daily_events", email);
        // Open the day so the counters have an owner date.
        getData(token, DAILY);

        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);

        LocalDate today = dailyChallenges.businessDate();
        UUID userId = userIdOf(email);

        assertThat(counterValue(userId, today, DailyMetric.MISSIONS_COMPLETED)).isEqualTo(1);
        assertThat(counterValue(userId, today, DailyMetric.PUZZLES_SOLVED)).isEqualTo(1);
        assertThat(counterValue(userId, today, DailyMetric.XP_EARNED)).isPositive();
        assertThat(counterValue(userId, today, DailyMetric.COINS_EARNED)).isPositive();
    }

    @Test
    @DisplayName("evaluating completes today's objectives once and never pays twice")
    void evaluateCompletesOnce() throws Exception {
        String email = "daily_once@example.com";
        String token = signInNewPlayer("daily_once", email);
        UUID userId = userIdOf(email);

        var todays = dailyChallenges.todayFor(userId);
        assertThat(todays).isNotEmpty();

        // Credit every metric the drawn set could ask for, using the same entry
        // point a real game action uses. Summing per objective means any shared
        // metric is credited enough to satisfy the largest requirement.
        for (DailyChallengeView view : todays) {
            dailyChallenges.recordEvent(userId, view.requirementType(), view.requirement());
        }

        JsonNode first = postEvaluate(token);
        // Tier 0 completes; completing it opens prestige tier 1 (Phase 37),
        // whose rows now stand alongside at double the requirement.
        int tier1Rows = 0;
        for (JsonNode challenge : first.path("challenges")) {
            if (challenge.path("prestigeLevel").asInt() == 0) {
                assertThat(challenge.path("completed").asBoolean()).isTrue();
                assertThat(challenge.path("percentComplete").asInt()).isEqualTo(100);
            } else {
                tier1Rows++;
            }
        }
        assertThat(tier1Rows).isEqualTo(todays.size());

        PlayerProfile settled = profileOf(email);
        long coins = settled.getCoins();
        long xp = settled.getExperience();

        // The second evaluation re-reads the same totals, finds tier 0 already
        // complete, and pays nothing.
        JsonNode second = postEvaluate(token);
        for (JsonNode challenge : second.path("challenges")) {
            if (challenge.path("prestigeLevel").asInt() == 0) {
                assertThat(challenge.path("completed").asBoolean()).isTrue();
            }
        }
        assertThat(profileOf(email).getCoins()).isEqualTo(coins);
        assertThat(profileOf(email).getExperience()).isEqualTo(xp);

        // One tier-0 progress row per objective, all complete; lifetime
        // completions count those (plus any prestige rows the shared
        // metric totals already satisfied).
        var rows = dailyChallengeProgressRepository.findByUserId(userId);
        assertThat(rows.stream().filter(row -> row.getPrestigeLevel() == 0)).hasSize(todays.size());
        assertThat(rows.stream().filter(row -> row.getPrestigeLevel() == 0 && row.isCompleted()))
                .hasSize(todays.size());
        assertThat(dailyChallenges.lifetimeCompletions(userId)).isGreaterThanOrEqualTo(todays.size());
    }

    @Test
    @DisplayName("prestige tiers cascade on today's totals with scaled requirements and rewards")
    void prestigeTiersCascade() throws Exception {
        String email = "daily_prestige@example.com";
        String token = signInNewPlayer("daily_prestige", email);
        UUID userId = userIdOf(email);

        var todays = dailyChallenges.todayFor(userId);
        assertThat(todays).isNotEmpty();

        // Credit every metric the drawn set uses far beyond even tier 3's
        // quadrupled bar, through the same entry point real events use.
        todays.stream().map(DailyChallengeView::requirementType).distinct()
                .forEach(metric -> dailyChallenges.recordEvent(userId, metric, 1_000_000L));

        JsonNode evaluated = postEvaluate(token);
        JsonNode challenges = evaluated.path("challenges");

        // Four tiers (0..3) x today's set, every row complete.
        assertThat(challenges).hasSize(todays.size() * 4);
        for (int tier = 0; tier <= 3; tier++) {
            int atTier = 0;
            for (JsonNode challenge : challenges) {
                if (challenge.path("prestigeLevel").asInt() == tier) {
                    atTier++;
                    assertThat(challenge.path("completed").asBoolean())
                            .as("tier %d %s", tier, challenge.path("code").asText())
                            .isTrue();
                }
            }
            assertThat(atTier).isEqualTo(todays.size());
        }

        // Tier 3 figures scale off the tier-0 base for the same objective:
        // requirement x4, reward x2.5.
        DailyChallengeView base = todays.get(0);
        JsonNode tier3 = null;
        for (JsonNode challenge : challenges) {
            if (challenge.path("prestigeLevel").asInt() == 3
                    && base.code().equals(challenge.path("code").asText())) {
                tier3 = challenge;
            }
        }
        assertThat(tier3).isNotNull();
        assertThat(tier3.path("requirement").asInt()).isEqualTo(base.requirement() * 4);
        assertThat(tier3.path("reward").path("experience").asLong())
                .isEqualTo(base.reward().experience() * 5 / 2);
        assertThat(tier3.path("reward").path("coins").asLong())
                .isEqualTo(base.reward().coins() * 5 / 2);

        // A second evaluation pays nothing across any tier.
        PlayerProfile settled = profileOf(email);
        long coins = settled.getCoins();
        long xp = settled.getExperience();
        postEvaluate(token);
        assertThat(profileOf(email).getCoins()).isEqualTo(coins);
        assertThat(profileOf(email).getExperience()).isEqualTo(xp);
    }

    @Test
    @DisplayName("a full sweep at prestige tier 3 unlocks the Perfect Prestige Day capstone")
    void perfectPrestigeDayUnlocks() throws Exception {
        String email = "daily_perfect@example.com";
        String token = signInNewPlayer("daily_perfect", email);
        UUID userId = userIdOf(email);

        // Locked before anything is credited today.
        JsonNode before = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_DAY");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isZero();

        // Sweep today at every tier (the cascade test's setup), then evaluate.
        var todays = dailyChallenges.todayFor(userId);
        todays.stream().map(DailyChallengeView::requirementType).distinct()
                .forEach(metric -> dailyChallenges.recordEvent(userId, metric, 1_000_000L));
        postEvaluate(token);

        JsonNode after = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_DAY");
        assertThat(after.path("unlocked").asBoolean()).isTrue();
        assertThat(after.path("progress").asLong()).isGreaterThanOrEqualTo(1);

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PERFECT_PRESTIGE_DAY".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Perfect Day");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("seven perfect prestige days unlock the Perfect Prestige Week capstone")
    void perfectPrestigeWeekUnlocks() throws Exception {
        String email = "daily_perfect_week@example.com";
        String token = signInNewPlayer("daily_week", email);
        UUID userId = userIdOf(email);

        JsonNode before = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_WEEK");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isZero();
        assertThat(before.path("requirement").asLong()).isEqualTo(7);

        // Six past perfect days: materialise each date's frozen set and
        // record every objective complete at prestige tier 3.
        LocalDate today = dailyChallenges.businessDate();
        for (int daysAgo = 1; daysAgo <= 6; daysAgo++) {
            for (DailyChallenge challenge : dailyChallenges.forDate(today.minusDays(daysAgo))) {
                DailyChallengeProgress row = DailyChallengeProgress.forPrestige(userId, challenge, 3);
                row.completeIfSatisfied((long) challenge.getRequirementValue() * 4, challenge, Instant.now());
                progressRows.saveAndFlush(row);
            }
        }

        JsonNode sixDays = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_WEEK");
        assertThat(sixDays.path("unlocked").asBoolean()).isFalse();
        assertThat(sixDays.path("progress").asLong()).isEqualTo(6);

        // The seventh is today, swept through the real cascade.
        var todays = dailyChallenges.todayFor(userId);
        todays.stream().map(DailyChallengeView::requirementType).distinct()
                .forEach(metric -> dailyChallenges.recordEvent(userId, metric, 1_000_000L));
        postEvaluate(token);

        JsonNode after = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_WEEK");
        assertThat(after.path("unlocked").asBoolean()).isTrue();
        assertThat(after.path("progress").asLong()).isEqualTo(7);

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PERFECT_PRESTIGE_WEEK".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Perfect Week");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("thirty perfect prestige days unlock the Perfect Prestige Month capstone")
    void perfectPrestigeMonthUnlocks() throws Exception {
        String email = "daily_perfect_month@example.com";
        String token = signInNewPlayer("daily_month", email);
        UUID userId = userIdOf(email);

        JsonNode before = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_MONTH");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isZero();
        assertThat(before.path("requirement").asLong()).isEqualTo(30);

        // Twenty-nine past perfect days: materialise each date's frozen set
        // and record every objective complete at prestige tier 3.
        LocalDate today = dailyChallenges.businessDate();
        for (int daysAgo = 1; daysAgo <= 29; daysAgo++) {
            for (DailyChallenge challenge : dailyChallenges.forDate(today.minusDays(daysAgo))) {
                DailyChallengeProgress row = DailyChallengeProgress.forPrestige(userId, challenge, 3);
                row.completeIfSatisfied((long) challenge.getRequirementValue() * 4, challenge, Instant.now());
                progressRows.saveAndFlush(row);
            }
        }

        JsonNode twentyNineDays = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_MONTH");
        assertThat(twentyNineDays.path("unlocked").asBoolean()).isFalse();
        assertThat(twentyNineDays.path("progress").asLong()).isEqualTo(29);

        // The thirtieth is today, swept through the real cascade.
        var todays = dailyChallenges.todayFor(userId);
        todays.stream().map(DailyChallengeView::requirementType).distinct()
                .forEach(metric -> dailyChallenges.recordEvent(userId, metric, 1_000_000L));
        postEvaluate(token);

        JsonNode after = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_MONTH");
        assertThat(after.path("unlocked").asBoolean()).isTrue();
        assertThat(after.path("progress").asLong()).isEqualTo(30);

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PERFECT_PRESTIGE_MONTH".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Perfect Month");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("365 perfect prestige days unlock the Perfect Prestige Year capstone")
    void perfectPrestigeYearUnlocks() throws Exception {
        String email = "daily_perfect_year@example.com";
        String token = signInNewPlayer("daily_year", email);
        UUID userId = userIdOf(email);

        JsonNode before = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_YEAR");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isZero();
        assertThat(before.path("requirement").asLong()).isEqualTo(365);

        // 364 past perfect days: materialise each date's frozen set and
        // record every objective complete at prestige tier 3.
        LocalDate today = dailyChallenges.businessDate();
        for (int daysAgo = 1; daysAgo <= 364; daysAgo++) {
            List<DailyChallengeProgress> rows = new ArrayList<>();
            for (DailyChallenge challenge : dailyChallenges.forDate(today.minusDays(daysAgo))) {
                DailyChallengeProgress row = DailyChallengeProgress.forPrestige(userId, challenge, 3);
                row.completeIfSatisfied((long) challenge.getRequirementValue() * 4, challenge, Instant.now());
                rows.add(row);
            }
            progressRows.saveAllAndFlush(rows);
        }

        JsonNode yearShort = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_YEAR");
        assertThat(yearShort.path("unlocked").asBoolean()).isFalse();
        assertThat(yearShort.path("progress").asLong()).isEqualTo(364);

        // The 365th is today, swept through the real cascade.
        var todays = dailyChallenges.todayFor(userId);
        todays.stream().map(DailyChallengeView::requirementType).distinct()
                .forEach(metric -> dailyChallenges.recordEvent(userId, metric, 1_000_000L));
        postEvaluate(token);

        JsonNode after = findAchievement(getData(token, "/api/v1/player/achievements"), "PERFECT_PRESTIGE_YEAR");
        assertThat(after.path("unlocked").asBoolean()).isTrue();
        assertThat(after.path("progress").asLong()).isEqualTo(365);

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PERFECT_PRESTIGE_YEAR".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Perfect Year");
            }
        }
        assertThat(owned).isTrue();
    }

    private static JsonNode findAchievement(JsonNode catalogue, String code) {
        for (JsonNode node : catalogue) {
            if (code.equals(node.path("code").asText())) {
                return node;
            }
        }
        throw new AssertionError("Achievement " + code + " was not in the catalogue");
    }

    @Test
    @DisplayName("evaluate ignores any client-supplied progress")
    void evaluateIgnoresClientBody() throws Exception {
        String email = "daily_body@example.com";
        String token = signInNewPlayer("daily_body", email);
        UUID userId = userIdOf(email);

        // A body that would complete everything if it were trusted. The endpoint
        // declares none, so this is discarded.
        MvcResult result = mockMvc.perform(authPost(DAILY + "/evaluate", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"missionsCompleted\":99,\"xpEarned\":999999,\"coins\":999999}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        for (JsonNode challenge : data.path("challenges")) {
            assertThat(challenge.path("completed").asBoolean()).isFalse();
            assertThat(challenge.path("progress").asLong()).isZero();
        }

        // And nothing was recorded against any real counter.
        assertThat(counters.findByUserIdAndBusinessDate(userId, dailyChallenges.businessDate()))
                .isEmpty();
    }

    @Test
    @DisplayName("the daily routes require a token")
    void requiresToken() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get(DAILY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post(DAILY + "/evaluate"))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode postEvaluate(String token) throws Exception {
        MvcResult result = mockMvc.perform(authPost(DAILY + "/evaluate", token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private long counterValue(UUID userId, LocalDate date, DailyMetric metric) {
        return counters.findByUserIdAndBusinessDateAndMetric(userId, date, metric)
                .orElseThrow(() -> new AssertionError("no counter for " + metric))
                .getValue();
    }

    private static Set<String> codesOf(JsonNode challenges) {
        Set<String> codes = new HashSet<>();
        challenges.forEach(challenge -> codes.add(challenge.path("code").asText()));
        return codes;
    }
}
