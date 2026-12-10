package com.cyberheist.duel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Async puzzle duels (Phase 12): challenge, accept, race on separate
 * clocks, and the forfeit/expiry endings. Elapsed-time outcomes are made
 * deterministic by backdating an attempt's start in the database, the
 * same trick the expiry tests use for windows.
 */
class DuelIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private PuzzleAttemptRepository puzzleAttempts;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ------------------------------------------------------------- helpers

    private void befriend(String aliceToken, String bobToken, String bobUsername) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/friends/requests", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", bobUsername))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID requestId = UUID.fromString(objectMapper.readTree(body).at("/data/id").asText());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", bobToken))
                .andExpect(status().isOk());
    }

    private JsonNode createDuel(String token, UUID opponentId) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/duels", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", opponentId.toString(),
                                "puzzleType", "SEQUENCE",
                                "difficulty", "EASY"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode acceptDuel(String token, UUID duelId) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/accept", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode startDuel(String token, UUID duelId) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/start", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode submit(String token, UUID duelId, UUID puzzleId, String answer) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/submit", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("puzzleId", puzzleId.toString(), "answer", answer))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode getDuel(String token, UUID duelId) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/duels/" + duelId, token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private PuzzleAttempt attemptOf(UUID duelId, String email) {
        return puzzleAttempts.findByDuelId(duelId).stream()
                .filter(attempt -> attempt.getUserId().equals(userIdOf(email)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no duel attempt yet"));
    }

    /** Moves an attempt's start into the past so its measured elapsed time is larger. */
    private void backdateAttemptStart(UUID duelId, String email, long secondsAgo) {
        jdbcTemplate.update(
                "UPDATE puzzle_attempts SET started_at = ? WHERE duel_id = ? AND user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(secondsAgo)), duelId, userIdOf(email));
    }

    private boolean achievementUnlocked(String token, String code) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/achievements", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode achievement : objectMapper.readTree(body).at("/data")) {
            if (code.equals(achievement.at("/code").asText())) {
                return achievement.at("/unlocked").asBoolean();
            }
        }
        return false;
    }

    // --------------------------------------------------------------- tests

    @Test
    @DisplayName("the faster correct answer wins and is paid; the milestone follows")
    void fasterCorrectAnswerWinsTheDuel() throws Exception {
        String aliceEmail = "duel1_alice@example.com";
        String aliceToken = signInNewPlayer("duel1_alice", aliceEmail);
        String bobEmail = "duel1_bob@example.com";
        String bobToken = signInNewPlayer("duel1_bob", bobEmail);
        befriend(aliceToken, bobToken, "duel1_bob");

        JsonNode duel = createDuel(aliceToken, userIdOf(bobEmail));
        assertThat(duel.at("/status").asText()).isEqualTo("PENDING");
        UUID duelId = UUID.fromString(duel.at("/id").asText());

        JsonNode accepted = acceptDuel(bobToken, duelId);
        assertThat(accepted.at("/status").asText()).isEqualTo("ACTIVE");

        long aliceXpBefore = profileOf(aliceEmail).getExperience();
        long aliceCoinsBefore = profileOf(aliceEmail).getCoins();

        // Alice plays immediately and is correct first: duel waits for Bob.
        JsonNode alicePlay = startDuel(aliceToken, duelId);
        UUID alicePuzzleId = UUID.fromString(alicePlay.at("/puzzle/puzzleId").asText());
        JsonNode aliceSubmit = submit(aliceToken, duelId, alicePuzzleId,
                correctAnswerFor(attemptOf(duelId, aliceEmail)));
        assertThat(aliceSubmit.at("/outcome").asText()).isEqualTo("WAITING_FOR_OPPONENT");
        assertThat(aliceSubmit.at("/duel/status").asText()).isEqualTo("ACTIVE");

        // Bob plays too, but his clock started a minute ago: slower, so he loses.
        JsonNode bobPlay = startDuel(bobToken, duelId);
        UUID bobPuzzleId = UUID.fromString(bobPlay.at("/puzzle/puzzleId").asText());
        backdateAttemptStart(duelId, bobEmail, 60);
        JsonNode bobSubmit = submit(bobToken, duelId, bobPuzzleId,
                correctAnswerFor(attemptOf(duelId, bobEmail)));

        assertThat(bobSubmit.at("/outcome").asText()).isEqualTo("LOST");
        assertThat(bobSubmit.at("/duel/status").asText()).isEqualTo("COMPLETED");
        assertThat(bobSubmit.at("/duel/winnerUsername").asText()).isEqualTo("duel1_alice");
        assertThat(bobSubmit.at("/duel/myElapsedSeconds").asLong())
                .isGreaterThan(bobSubmit.at("/duel/opponentElapsedSeconds").asLong());

        // Winner paid (100 XP / 75 coins base, plus any milestone awards).
        assertThat(profileOf(aliceEmail).getExperience() - aliceXpBefore).isGreaterThanOrEqualTo(100);
        assertThat(profileOf(aliceEmail).getCoins() - aliceCoinsBefore).isGreaterThanOrEqualTo(75);
        assertThat(achievementUnlocked(aliceToken, "FIRST_DUEL_WON")).isTrue();

        // Replaying Alice's submission pays nothing again.
        long xpAfterWin = profileOf(aliceEmail).getExperience();
        submit(aliceToken, duelId, alicePuzzleId, correctAnswerFor(attemptOf(duelId, aliceEmail)));
        assertThat(profileOf(aliceEmail).getExperience()).isEqualTo(xpAfterWin);
    }

    @Test
    @DisplayName("a wrong answer loses the duel immediately")
    void wrongAnswerLosesImmediately() throws Exception {
        String aliceEmail = "duel2_alice@example.com";
        String aliceToken = signInNewPlayer("duel2_alice", aliceEmail);
        String bobEmail = "duel2_bob@example.com";
        String bobToken = signInNewPlayer("duel2_bob", bobEmail);
        befriend(aliceToken, bobToken, "duel2_bob");

        UUID duelId = UUID.fromString(createDuel(aliceToken, userIdOf(bobEmail)).at("/id").asText());
        acceptDuel(bobToken, duelId);
        JsonNode play = startDuel(aliceToken, duelId);

        JsonNode result = submit(aliceToken, duelId,
                UUID.fromString(play.at("/puzzle/puzzleId").asText()), "definitely-not-the-answer");

        assertThat(result.at("/outcome").asText()).isEqualTo("INCORRECT");
        assertThat(result.at("/duel/status").asText()).isEqualTo("COMPLETED");
        assertThat(result.at("/duel/winnerUsername").asText()).isEqualTo("duel2_bob");
    }

    @Test
    @DisplayName("duels require friendship, a distinct opponent, and no already-open duel")
    void creationRules() throws Exception {
        String aliceToken = signInNewPlayer("duel3_alice", "duel3_alice@example.com");
        String bobEmail = "duel3_bob@example.com";
        String bobToken = signInNewPlayer("duel3_bob", bobEmail);
        String carolEmail = "duel3_carol@example.com";
        signInNewPlayer("duel3_carol", carolEmail);

        // Stranger: not friends yet.
        mockMvc.perform(authPost("/api/v1/player/duels", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", userIdOf(carolEmail).toString(),
                                "puzzleType", "SEQUENCE", "difficulty", "EASY"))))
                .andExpect(status().isBadRequest());

        // Self and unknown.
        mockMvc.perform(authPost("/api/v1/player/duels", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", userIdOf("duel3_alice@example.com").toString(),
                                "puzzleType", "SEQUENCE", "difficulty", "EASY"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authPost("/api/v1/player/duels", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", UUID.randomUUID().toString(),
                                "puzzleType", "SEQUENCE", "difficulty", "EASY"))))
                .andExpect(status().isNotFound());

        befriend(aliceToken, bobToken, "duel3_bob");
        createDuel(aliceToken, userIdOf(bobEmail));

        // Second open duel between the same pair, either direction, conflicts.
        mockMvc.perform(authPost("/api/v1/player/duels", bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", userIdOf("duel3_alice@example.com").toString(),
                                "puzzleType", "CIPHER", "difficulty", "HARD"))))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("a declined duel issues no puzzle, and non-participants cannot see a duel")
    void declineAndVisibility() throws Exception {
        String aliceEmail = "duel4_alice@example.com";
        String aliceToken = signInNewPlayer("duel4_alice", aliceEmail);
        String bobEmail = "duel4_bob@example.com";
        String bobToken = signInNewPlayer("duel4_bob", bobEmail);
        String carolToken = signInNewPlayer("duel4_carol", "duel4_carol@example.com");
        befriend(aliceToken, bobToken, "duel4_bob");

        UUID duelId = UUID.fromString(createDuel(aliceToken, userIdOf(bobEmail)).at("/id").asText());

        // The challenger cannot answer their own challenge...
        mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/accept", aliceToken))
                .andExpect(status().isNotFound());
        // ...and a stranger cannot even see the duel exists.
        mockMvc.perform(authGet("/api/v1/player/duels/" + duelId, carolToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(authPost("/api/v1/player/duels/" + duelId + "/decline", bobToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.data.status").value("DECLINED"));

        JsonNode play = startDuel(aliceToken, duelId);
        assertThat(play.at("/duel/status").asText()).isEqualTo("DECLINED");
        assertThat(play.at("/puzzle").isMissingNode() || play.at("/puzzle").isNull()).isTrue();
    }

    @Test
    @DisplayName("an expired attempt forfeits, and an unplayed duel past its deadline expires drawn")
    void expiryResolution() throws Exception {
        // Pair 1: Alice starts, her window lapses unanswered; Bob never plays.
        String aliceEmail = "duel5_alice@example.com";
        String aliceToken = signInNewPlayer("duel5_alice", aliceEmail);
        String bobEmail = "duel5_bob@example.com";
        String bobToken = signInNewPlayer("duel5_bob", bobEmail);
        befriend(aliceToken, bobToken, "duel5_bob");
        UUID duelId = UUID.fromString(createDuel(aliceToken, userIdOf(bobEmail)).at("/id").asText());
        acceptDuel(bobToken, duelId);
        startDuel(aliceToken, duelId);
        Instant windowStart = Instant.now().minusSeconds(300);
        jdbcTemplate.update("UPDATE puzzle_attempts SET started_at = ?, expires_at = ? WHERE duel_id = ?",
                Timestamp.from(windowStart), Timestamp.from(windowStart.plusSeconds(120)), duelId);

        JsonNode resolved = getDuel(bobToken, duelId);
        // Her window lapsed unanswered: a decided forfeit, so COMPLETED with Bob the winner.
        assertThat(resolved.at("/duel/status").asText()).isEqualTo("COMPLETED");
        assertThat(resolved.at("/duel/winnerUsername").asText()).isEqualTo("duel5_bob");

        // Pair 2: activated long ago, neither side ever started: drawn expiry.
        String carolEmail = "duel6_carol@example.com";
        String carolToken = signInNewPlayer("duel6_carol", carolEmail);
        String daveEmail = "duel6_dave@example.com";
        String daveToken = signInNewPlayer("duel6_dave", daveEmail);
        befriend(carolToken, daveToken, "duel6_dave");
        UUID duel2 = UUID.fromString(createDuel(carolToken, userIdOf(daveEmail)).at("/id").asText());
        acceptDuel(daveToken, duel2);
        jdbcTemplate.update("UPDATE duels SET activated_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(25 * 3600)), duel2);

        JsonNode expired = getDuel(carolToken, duel2);
        assertThat(expired.at("/duel/status").asText()).isEqualTo("EXPIRED");
        assertThat(expired.at("/duel/winnerUsername").isMissingNode()
                || expired.at("/duel/winnerUsername").isNull()).isTrue();
    }

    @Test
    @DisplayName("duel endpoints require authentication")
    void endpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/player/duels"))
                .andExpect(status().isUnauthorized());
        MvcResult ignored = mockMvc.perform(post("/api/v1/player/duels")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized()).andReturn();
        assertThat(ignored.getResponse().getStatus()).isEqualTo(401);
    }
}
