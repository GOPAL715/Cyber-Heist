package com.cyberheist.daily;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.game.GameProperties;
import com.cyberheist.player.PlayerProfile;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.HashSet;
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
        for (JsonNode challenge : first.path("challenges")) {
            assertThat(challenge.path("completed").asBoolean()).isTrue();
            assertThat(challenge.path("percentComplete").asInt()).isEqualTo(100);
        }

        PlayerProfile settled = profileOf(email);
        long coins = settled.getCoins();
        long xp = settled.getExperience();

        // The second evaluation re-reads the same totals, finds everything already
        // complete, and pays nothing.
        JsonNode second = postEvaluate(token);
        for (JsonNode challenge : second.path("challenges")) {
            assertThat(challenge.path("completed").asBoolean()).isTrue();
        }
        assertThat(profileOf(email).getCoins()).isEqualTo(coins);
        assertThat(profileOf(email).getExperience()).isEqualTo(xp);

        // One progress row per objective, and a lifetime count that matches.
        assertThat(dailyChallengeProgressRepository.findByUserId(userId)).hasSize(todays.size());
        assertThat(dailyChallenges.lifetimeCompletions(userId)).isEqualTo(todays.size());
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
