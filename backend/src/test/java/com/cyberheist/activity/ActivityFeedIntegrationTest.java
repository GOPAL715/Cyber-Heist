package com.cyberheist.activity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

/**
 * Friends see each other's headline moments (Phase 11): achievement
 * unlocks, boss victories and level-ups recorded at the single doors those
 * events pass through, and nothing from strangers or from themselves.
 *
 * <p>Phase 20 adds the everyone feed beside it: the same recorded public
 * summaries from every enabled account but the caller's.
 */
class ActivityFeedIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ActivityEventRepository activityEvents;

    private void record(UUID userId, ActivityType type, String detail) {
        activityEvents.saveAndFlush(new ActivityEvent(UUID.randomUUID(), userId, type, detail));
    }

    private List<String> usernames(JsonNode feed) {
        List<String> names = new ArrayList<>();
        for (JsonNode item : feed) {
            names.add(item.path("username").asText());
        }
        return names;
    }

    /** Befriends the two players through the real request/accept flow. */
    private void befriend(String aliceToken, String aliceUsername, String bobToken, String bobUsername) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/friends/requests", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", bobUsername))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID requestId = UUID.fromString(objectMapper.readTree(body).at("/data/id").asText());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", bobToken))
                .andExpect(status().isOk());
    }

    private JsonNode feed(String token) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/friends/activity", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private static boolean hasActivity(JsonNode feed, String username, String type, String detailPart) {
        for (JsonNode item : feed) {
            if (username.equals(item.at("/username").asText())
                    && type.equals(item.at("/type").asText())
                    && item.at("/detail").asText().contains(detailPart)) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("an achievement unlock appears in a friend's feed, not the player's own")
    void achievementAppearsInFriendFeed() throws Exception {
        String aliceEmail = "act1_alice@example.com";
        String aliceToken = signInNewPlayer("act1_alice", aliceEmail);
        String bobToken = signInNewPlayer("act1_bob", "act1_bob@example.com");
        befriend(aliceToken, "act1_alice", bobToken, "act1_bob");

        completeMissionThroughPuzzle(aliceToken, "RECON_PERIMETER", aliceEmail);

        assertThat(hasActivity(feed(bobToken), "act1_alice", "ACHIEVEMENT_UNLOCKED", "First Steps")).isTrue();

        for (JsonNode item : feed(aliceToken)) {
            assertThat(item.at("/username").asText()).isNotEqualTo("act1_alice");
        }
    }

    @Test
    @DisplayName("a boss victory appears in a friend's feed with the boss's name")
    void bossVictoryAppearsInFriendFeed() throws Exception {
        String aliceEmail = "act2_alice@example.com";
        String aliceToken = signInNewPlayer("act2_alice", aliceEmail);
        String bobToken = signInNewPlayer("act2_bob", "act2_bob@example.com");
        befriend(aliceToken, "act2_alice", bobToken, "act2_bob");

        levelUpTo(aliceEmail, 10);
        setEnergy(aliceEmail, 100);
        startBoss(aliceToken, bossId("THE_FIREWALL"));
        defeatBoss(aliceToken, aliceEmail, 3);

        assertThat(hasActivity(feed(bobToken), "act2_alice", "BOSS_VICTORY", "Firewall")).isTrue();
    }

    @Test
    @DisplayName("a level-up appears in a friend's feed")
    void levelUpAppearsInFriendFeed() throws Exception {
        String aliceEmail = "act3_alice@example.com";
        String aliceToken = signInNewPlayer("act3_alice", aliceEmail);
        String bobToken = signInNewPlayer("act3_bob", "act3_bob@example.com");
        befriend(aliceToken, "act3_alice", bobToken, "act3_bob");

        applyExperience(aliceEmail, 100);

        assertThat(hasActivity(feed(bobToken), "act3_alice", "LEVEL_UP", "Reached level 2")).isTrue();
    }

    @Test
    @DisplayName("a stranger's activity never appears in the feed")
    void strangerActivityIsInvisible() throws Exception {
        String bobToken = signInNewPlayer("act4_bob", "act4_bob@example.com");
        String carolEmail = "act4_carol@example.com";
        String carolToken = signInNewPlayer("act4_carol", carolEmail);

        completeMissionThroughPuzzle(carolToken, "RECON_PERIMETER", carolEmail);

        for (JsonNode item : feed(bobToken)) {
            assertThat(item.at("/username").asText()).isNotEqualTo("act4_carol");
        }
    }

    @Test
    @DisplayName("the feed requires authentication")
    void feedRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/player/friends/activity"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("global feed shows strangers' public events, excludes the caller's own and disabled accounts")
    void globalFeedExcludesSelfAndDisabled() throws Exception {
        String callerToken = signInNewPlayer("feed_caller", "feed_caller@example.com");
        signInNewPlayer("feed_stranger", "feed_stranger@example.com");
        signInNewPlayer("feed_champ", "feed_champ@example.com");
        var disabled = registerDisabledPlayer("feed_disabled", "feed_disabled@example.com");

        record(userIdOf("feed_stranger@example.com"), ActivityType.LEVEL_UP, "Reached level 12");
        record(userIdOf("feed_champ@example.com"), ActivityType.TOURNAMENT_PRIZE,
                "Finished #1 in the weekly tournament (week of 2026-11-30): +1000 coins, +500 XP");
        record(userIdOf("feed_caller@example.com"), ActivityType.LEVEL_UP, "Reached level 3");
        record(disabled.getId(), ActivityType.BOSS_VICTORY, "Defeated The Firewall");

        JsonNode feed = getData(callerToken, "/api/v1/player/activity/global?limit=50");
        List<String> names = usernames(feed);

        assertThat(names).contains("feed_stranger", "feed_champ");
        assertThat(names).doesNotContain("feed_caller", "feed_disabled");

        boolean sawTournamentPrize = false;
        for (JsonNode item : feed) {
            if ("feed_champ".equals(item.path("username").asText())) {
                assertThat(item.path("type").asText()).isEqualTo("TOURNAMENT_PRIZE");
                sawTournamentPrize = true;
            }
        }
        assertThat(sawTournamentPrize).isTrue();
    }

    @Test
    @DisplayName("global feed limit defaults and clamps like the friends feed")
    void globalFeedLimitClamped() throws Exception {
        String token = signInNewPlayer("feed_limit", "feed_limit@example.com");
        signInNewPlayer("feed_source", "feed_source@example.com");
        record(userIdOf("feed_source@example.com"), ActivityType.ACHIEVEMENT_UNLOCKED, "First Steps");

        assertThat(getData(token, "/api/v1/player/activity/global?limit=1")).hasSize(1);
        assertThat(getData(token, "/api/v1/player/activity/global?limit=0")).hasSizeLessThanOrEqualTo(20);
        assertThat(getData(token, "/api/v1/player/activity/global?limit=1000")).hasSizeLessThanOrEqualTo(50);
    }

    @Test
    @DisplayName("the global feed is authenticated-only")
    void globalFeedRequiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/player/activity/global"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    // ------------------------------------------------------------------
    // Phase 23: keyset cursor pagination.
    //
    // Fixture events are future-dated so they sort ahead of every real
    // event other tests wrote into the shared database - page contents
    // are then exactly this test's events, in any execution order.
    // ------------------------------------------------------------------

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private void backdateTo(UUID userId, String detail, Instant at) {
        int updated = jdbcTemplate.update(
                "UPDATE activity_events SET created_at = ? WHERE user_id = ? AND detail = ?",
                Timestamp.from(at), userId, detail);
        assertThat(updated).isEqualTo(1);
    }

    private List<String> details(JsonNode feed) {
        List<String> result = new ArrayList<>();
        for (JsonNode item : feed) {
            result.add(item.path("detail").asText());
        }
        return result;
    }

    private String nextPageUrl(JsonNode page, int limit) {
        JsonNode last = page.get(page.size() - 1);
        return "/api/v1/player/activity/global?limit=" + limit
                + "&before=" + last.path("createdAt").asText()
                + "&beforeId=" + last.path("id").asText();
    }

    private List<JsonNode> onlyDetails(JsonNode feed, String prefix) {
        List<JsonNode> result = new ArrayList<>();
        for (JsonNode item : feed) {
            if (item.path("detail").asText().startsWith(prefix)) {
                result.add(item);
            }
        }
        return result;
    }

    @Test
    @DisplayName("cursor pages walk the whole feed without overlap or skips")
    void globalFeedCursorPagesWithoutOverlap() throws Exception {
        String callerToken = signInNewPlayer("page_caller", "page_caller@example.com");
        signInNewPlayer("page_source", "page_source@example.com");
        UUID source = userIdOf("page_source@example.com");
        Instant base = Instant.now().plus(Duration.ofDays(30));
        for (int i = 0; i < 5; i++) {
            record(source, ActivityType.LEVEL_UP, "PageEvent-" + i);
            backdateTo(source, "PageEvent-" + i, base.plus(Duration.ofMinutes(i)));
        }

        // Assertions filter to this test's fixtures: other tests' real
        // events (all older than these future-dated ones) may legitimately
        // fill the tail of a page in the shared database.
        JsonNode page1 = getData(callerToken, "/api/v1/player/activity/global?limit=50");
        List<JsonNode> ours = onlyDetails(page1, "PageEvent-");
        assertThat(details(page1)).containsSubsequence("PageEvent-4", "PageEvent-3", "PageEvent-2", "PageEvent-1", "PageEvent-0");
        assertThat(ours).hasSize(5);

        // Resuming from PageEvent-3's cursor yields exactly the next two.
        JsonNode pageEvent3 = ours.get(1);
        JsonNode resumed = getData(callerToken,
                "/api/v1/player/activity/global?limit=2&before=" + pageEvent3.path("createdAt").asText()
                        + "&beforeId=" + pageEvent3.path("id").asText());
        assertThat(details(resumed)).containsExactly("PageEvent-2", "PageEvent-1");

        // And resuming past the end of page 1 never repeats our events.
        JsonNode page2 = getData(callerToken, nextPageUrl(page1, 50));
        assertThat(onlyDetails(page2, "PageEvent-")).isEmpty();
    }

    @Test
    @DisplayName("cursor breaks same-instant ties by id, so tied events are not skipped")
    void globalFeedCursorBreaksTiesById() throws Exception {
        String callerToken = signInNewPlayer("tie_caller", "tie_caller@example.com");
        signInNewPlayer("tie_source", "tie_source@example.com");
        UUID source = userIdOf("tie_source@example.com");
        Instant sameInstant = Instant.now().plus(Duration.ofDays(90));
        record(source, ActivityType.LEVEL_UP, "TieEvent-A");
        backdateTo(source, "TieEvent-A", sameInstant);
        record(source, ActivityType.LEVEL_UP, "TieEvent-B");
        backdateTo(source, "TieEvent-B", sameInstant);

        JsonNode page1 = getData(callerToken, "/api/v1/player/activity/global?limit=1");
        assertThat(details(page1)).hasSize(1);
        String first = details(page1).get(0);
        assertThat(first).isIn("TieEvent-A", "TieEvent-B");

        JsonNode page2 = getData(callerToken, nextPageUrl(page1, 1));
        assertThat(details(page2)).hasSize(1);
        assertThat(details(page2).get(0)).isNotEqualTo(first);
        assertThat(details(page2).get(0)).isIn("TieEvent-A", "TieEvent-B");
    }

    @Test
    @DisplayName("an incomplete or malformed cursor is a 400, never a silent first page")
    void malformedCursorRejected() throws Exception {
        String token = signInNewPlayer("page_bad", "page_bad@example.com");
        String now = Instant.now().toString();
        String id = UUID.randomUUID().toString();

        mockMvc.perform(authGet("/api/v1/player/activity/global?before=" + now, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Feed cursor must include both the timestamp and the id"));
        mockMvc.perform(authGet("/api/v1/player/activity/global?beforeId=" + id, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Feed cursor must include both the timestamp and the id"));
        mockMvc.perform(authGet("/api/v1/player/activity/global?before=not-a-date&beforeId=" + id, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid feed cursor"));
    }
}
