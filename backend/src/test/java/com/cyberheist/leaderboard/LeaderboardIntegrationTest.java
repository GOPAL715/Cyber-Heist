package com.cyberheist.leaderboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;

/**
 * Leaderboards rank what the tables already records. Fixture players are
 * given extreme profile values directly so ordering assertions do not
 * depend on anything other tests left in the shared database, and each
 * test registers its own uniquely-named players.
 */
class LeaderboardIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Sets level/XP/coins straight on the profile row. */
    private void setStanding(String email, int level, long experience, long coins) {
        jdbcTemplate.update(
                "UPDATE player_profiles SET level = ?, experience = ?, coins = ? "
                        + "WHERE user_id = (SELECT id FROM users WHERE email = ?)",
                level, experience, coins, email);
    }

    /** This class's fixture names, in the order they appear on a board. */
    private List<String> fixtureOrder(JsonNode entries) {
        List<String> names = new ArrayList<>();
        for (JsonNode entry : entries) {
            String username = entry.at("/username").asText();
            if (username.startsWith("lb")) {
                names.add(username);
            }
        }
        return names;
    }

    private JsonNode leaderboard(String token, String board) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/leaderboards/" + board, token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    @Test
    @DisplayName("level board orders by level then XP and reports the caller's own rank")
    void levelBoardRanksPlayers() throws Exception {
        String alphaToken = signInNewPlayer("lb1_alpha", "lb1_alpha@example.com");
        signInNewPlayer("lb1_bravo", "lb1_bravo@example.com");
        String charlieToken = signInNewPlayer("lb1_charlie", "lb1_charlie@example.com");
        setStanding("lb1_alpha@example.com", 90, 9_000_000, 100);
        setStanding("lb1_bravo@example.com", 80, 8_000_000, 200);
        setStanding("lb1_charlie@example.com", 70, 7_000_000, 50);

        JsonNode board = leaderboard(alphaToken, "level");
        assertThat(fixtureOrder(board.at("/entries"))).containsSubsequence("lb1_alpha", "lb1_bravo", "lb1_charlie");
        assertThat(board.at("/entries/0/username").asText()).isEqualTo("lb1_alpha");
        assertThat(board.at("/entries/0/rank").asLong()).isEqualTo(1);
        assertThat(board.at("/self/username").asText()).isEqualTo("lb1_alpha");
        assertThat(board.at("/self/rank").asLong()).isEqualTo(1);
        assertThat(board.at("/totalPlayers").asLong()).isGreaterThanOrEqualTo(3);

        JsonNode charlieView = leaderboard(charlieToken, "level");
        assertThat(charlieView.at("/self/username").asText()).isEqualTo("lb1_charlie");
        assertThat(charlieView.at("/self/rank").asLong()).isEqualTo(3);
    }

    @Test
    @DisplayName("coins board orders by coin balance")
    void coinsBoardRanksPlayers() throws Exception {
        String alphaToken = signInNewPlayer("lb2_alpha", "lb2_alpha@example.com");
        signInNewPlayer("lb2_bravo", "lb2_bravo@example.com");
        // Extreme coins, deliberately unremarkable levels: only this test's
        // fixtures can top the coins board.
        setStanding("lb2_alpha@example.com", 1, 100, 8_000_000);
        setStanding("lb2_bravo@example.com", 2, 200, 9_000_000);

        JsonNode board = leaderboard(alphaToken, "coins");
        assertThat(fixtureOrder(board.at("/entries"))).containsSubsequence("lb2_bravo", "lb2_alpha");
        assertThat(board.at("/entries/0/username").asText()).isEqualTo("lb2_bravo");
        assertThat(board.at("/entries/0/coins").asLong()).isEqualTo(9_000_000);
        assertThat(board.at("/self/rank").asLong()).isEqualTo(2);
    }

    @Test
    @DisplayName("bosses board counts victories from the encounter table")
    void bossesBoardCountsVictories() throws Exception {
        String alphaEmail = "lb3_alpha@example.com";
        String alphaToken = signInNewPlayer("lb3_alpha", alphaEmail);
        String bravoToken = signInNewPlayer("lb3_bravo", "lb3_bravo@example.com");
        setStanding("lb3_bravo@example.com", 5, 1_000, 0);

        levelUpTo(alphaEmail, 10);
        setEnergy(alphaEmail, 100);
        startBoss(alphaToken, bossId("THE_FIREWALL"));
        defeatBoss(alphaToken, alphaEmail, 3);

        // Assert on each caller's own row, which is always present with its
        // exact rank; in the full suite's shared database the top-50 page
        // alone cannot promise any particular fixture appears on it.
        JsonNode alphaSelf = leaderboard(alphaToken, "bosses").at("/self");
        JsonNode bravoSelf = leaderboard(bravoToken, "bosses").at("/self");
        assertThat(alphaSelf.at("/bossVictories").asLong()).isEqualTo(1);
        assertThat(bravoSelf.at("/bossVictories").asLong()).isEqualTo(0);
        assertThat(alphaSelf.at("/rank").asLong()).isLessThan(bravoSelf.at("/rank").asLong());
    }

    @Test
    @DisplayName("achievements board counts unlocked milestones")
    void achievementsBoardCountsUnlocks() throws Exception {
        String alphaEmail = "lb4_alpha@example.com";
        String alphaToken = signInNewPlayer("lb4_alpha", alphaEmail);
        String bravoEmail = "lb4_bravo@example.com";
        String bravoToken = signInNewPlayer("lb4_bravo", bravoEmail);
        String charlieToken = signInNewPlayer("lb4_charlie", "lb4_charlie@example.com");
        setStanding(alphaEmail, 3, 300, 0);
        setStanding(bravoEmail, 2, 200, 0);
        setStanding("lb4_charlie@example.com", 1, 100, 0);

        UUID firstSteps = achievementId("FIRST_STEPS");
        UUID fieldOperative = achievementId("FIELD_OPERATIVE");
        insertUnlock(alphaEmail, firstSteps);
        insertUnlock(alphaEmail, fieldOperative);
        insertUnlock(bravoEmail, firstSteps);

        // Own-row assertions, as in the bosses test: counts 2 > 1 > 0 force
        // this relative order on the board whatever else the shared
        // database contains, even when none of the three makes the top 50.
        JsonNode alphaSelf = leaderboard(alphaToken, "achievements").at("/self");
        JsonNode bravoSelf = leaderboard(bravoToken, "achievements").at("/self");
        JsonNode charlieSelf = leaderboard(charlieToken, "achievements").at("/self");
        assertThat(alphaSelf.at("/achievementsUnlocked").asLong()).isEqualTo(2);
        assertThat(bravoSelf.at("/achievementsUnlocked").asLong()).isEqualTo(1);
        assertThat(charlieSelf.at("/achievementsUnlocked").asLong()).isEqualTo(0);
        assertThat(alphaSelf.at("/rank").asLong())
                .isLessThan(bravoSelf.at("/rank").asLong())
                .isLessThan(charlieSelf.at("/rank").asLong());
    }

    @Test
    @DisplayName("an unknown board is rejected and boards require authentication")
    void unknownBoardAndAuthentication() throws Exception {
        String token = signInNewPlayer("lb5_alpha", "lb5_alpha@example.com");

        mockMvc.perform(authGet("/api/v1/player/leaderboards/gold", token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/player/leaderboards/level"))
                .andExpect(status().isUnauthorized());
    }

    private UUID achievementId(String code) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM achievements WHERE code = ?", UUID.class, code);
    }

    private void insertUnlock(String email, UUID achievementId) {
        jdbcTemplate.update(
                "INSERT INTO player_achievements (id, user_id, achievement_id, progress, unlocked, unlocked_at) "
                        + "VALUES (?, (SELECT id FROM users WHERE email = ?), ?, 1, TRUE, CURRENT_TIMESTAMP)",
                UUID.randomUUID(), email, achievementId);
    }
}
