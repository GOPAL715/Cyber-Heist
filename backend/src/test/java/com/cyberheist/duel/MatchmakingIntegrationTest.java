package com.cyberheist.duel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

/**
 * Random-opponent matchmaking (Phase 14): exact-terms pairing, first-come
 * fairness, cancel, stale expiry, and that a matched duel is a real duel.
 */
class MatchmakingIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** The queue is global state in a shared test database; start each test empty. */
    @org.junit.jupiter.api.BeforeEach
    void clearQueue() {
        jdbcTemplate.update("DELETE FROM matchmaking_queue");
    }

    private JsonNode enter(String token, String puzzleType, String difficulty) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/duels/matchmaking", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("puzzleType", puzzleType, "difficulty", difficulty))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode poll(String token) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/duels/matchmaking", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    @Test
    @DisplayName("two players searching on identical terms are matched into one active duel")
    void matchingPairsIdenticalTerms() throws Exception {
        String aliceToken = signInNewPlayer("mm1_alice", "mm1_alice@example.com");
        String bobToken = signInNewPlayer("mm1_bob", "mm1_bob@example.com");

        JsonNode aliceWait = enter(aliceToken, "SEQUENCE", "EASY");
        assertThat(aliceWait.at("/state").asText()).isEqualTo("WAITING");

        JsonNode bobMatched = enter(bobToken, "SEQUENCE", "EASY");
        assertThat(bobMatched.at("/state").asText()).isEqualTo("MATCHED");
        String duelId = bobMatched.at("/duelId").asText();
        assertThat(duelId).isNotBlank();

        JsonNode alicePoll = poll(aliceToken);
        assertThat(alicePoll.at("/state").asText()).isEqualTo("MATCHED");
        assertThat(alicePoll.at("/duelId").asText()).isEqualTo(duelId);

        // The earlier waiter is the challenger; the duel is live immediately.
        String body = mockMvc.perform(authGet("/api/v1/player/duels/" + duelId, aliceToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode duel = objectMapper.readTree(body).at("/data/duel");
        assertThat(duel.at("/status").asText()).isEqualTo("ACTIVE");
        assertThat(duel.at("/challengerUsername").asText()).isEqualTo("mm1_alice");
        assertThat(duel.at("/opponentUsername").asText()).isEqualTo("mm1_bob");
    }

    @Test
    @DisplayName("different terms never match")
    void differentTermsDoNotMatch() throws Exception {
        String aliceToken = signInNewPlayer("mm2_alice", "mm2_alice@example.com");
        String bobToken = signInNewPlayer("mm2_bob", "mm2_bob@example.com");

        enter(aliceToken, "SEQUENCE", "EASY");
        JsonNode bob = enter(bobToken, "CIPHER", "EASY");

        assertThat(bob.at("/state").asText()).isEqualTo("WAITING");
        assertThat(poll(aliceToken).at("/state").asText()).isEqualTo("WAITING");
    }

    @Test
    @DisplayName("re-entering never matches a player with themselves")
    void selfEnterDoesNotSelfMatch() throws Exception {
        String aliceToken = signInNewPlayer("mm3_alice", "mm3_alice@example.com");

        JsonNode first = enter(aliceToken, "SEQUENCE", "EASY");
        JsonNode again = enter(aliceToken, "SEQUENCE", "EASY");

        assertThat(first.at("/state").asText()).isEqualTo("WAITING");
        assertThat(again.at("/state").asText()).isEqualTo("WAITING");
        assertThat(again.at("/duelId").isMissingNode() || again.at("/duelId").isNull()).isTrue();
    }

    @Test
    @DisplayName("cancelling leaves the queue")
    void cancelLeavesQueue() throws Exception {
        String aliceToken = signInNewPlayer("mm4_alice", "mm4_alice@example.com");
        enter(aliceToken, "PATTERN", "HARD");

        mockMvc.perform(delete("/api/v1/player/duels/matchmaking")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.state").value("IDLE"));

        assertThat(poll(aliceToken).at("/state").asText()).isEqualTo("IDLE");
    }

    @Test
    @DisplayName("a stale search times out on the next poll and is gone after that")
    void staleSearchTimesOut() throws Exception {
        String aliceToken = signInNewPlayer("mm5_alice", "mm5_alice@example.com");
        enter(aliceToken, "LOGIC", "MEDIUM");

        jdbcTemplate.update("UPDATE matchmaking_queue SET created_at = ? WHERE user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(180)), userIdOf("mm5_alice@example.com"));

        assertThat(poll(aliceToken).at("/state").asText()).isEqualTo("TIMEOUT");
        assertThat(poll(aliceToken).at("/state").asText()).isEqualTo("IDLE");
    }

    @Test
    @DisplayName("a matched duel plays out through the normal duel flow")
    void matchedDuelIsPlayable() throws Exception {
        String aliceEmail = "mm6_alice@example.com";
        String aliceToken = signInNewPlayer("mm6_alice", aliceEmail);
        String bobToken = signInNewPlayer("mm6_bob", "mm6_bob@example.com");

        enter(aliceToken, "SEQUENCE", "EASY");
        JsonNode matched = enter(bobToken, "SEQUENCE", "EASY");
        UUID duelId = UUID.fromString(matched.at("/duelId").asText());

        String startBody = mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/start", aliceToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode puzzle = objectMapper.readTree(startBody).at("/data/puzzle");

        String submitBody = mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/submit", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "puzzleId", puzzle.at("/puzzleId").asText(),
                                "answer", "definitely-wrong"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode result = objectMapper.readTree(submitBody).at("/data");
        assertThat(result.at("/outcome").asText()).isEqualTo("INCORRECT");
        assertThat(result.at("/duel/status").asText()).isEqualTo("COMPLETED");
        assertThat(result.at("/duel/winnerUsername").asText()).isEqualTo("mm6_bob");
    }
}
