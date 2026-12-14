package com.cyberheist.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleType;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AccountDeletionIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("wrong password refuses; correct password deletes the account and its rows only (Phase 129)")
    void deletionRequiresPasswordAndRemovesEverything() throws Exception {
        String email = "delete_me@example.com";
        String token = signInNewPlayer("delete_me", email);
        UUID userId = userIdOf(email);
        UUID attemptId = seedAttempt(userId);

        String otherEmail = "delete_survivor@example.com";
        signInNewPlayer("delete_survivor", otherEmail);
        UUID otherId = userIdOf(otherEmail);
        UUID otherAttemptId = seedAttempt(otherId);

        // Wrong password: refused, account untouched.
        mockMvc.perform(delete("/api/v1/player/account")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Wr0ng!Passw0rd\"}"))
                .andExpect(status().isBadRequest());
        assertThat(userRepository.findById(userId)).isPresent();
        assertThat(puzzleRepository.findById(attemptId)).isPresent();

        // Correct password: account and its seeded rows are gone.
        mockMvc.perform(delete("/api/v1/player/account")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("password", VALID_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(userRepository.findById(userId)).isEmpty();
        assertThat(profileRepository.findByUserId(userId)).isEmpty();
        assertThat(puzzleRepository.findById(attemptId)).isEmpty();

        // The other player's account and history are untouched.
        assertThat(userRepository.findById(otherId)).isPresent();
        assertThat(puzzleRepository.findById(otherAttemptId)).isPresent();

        // Unauthenticated deletion is refused outright.
        mockMvc.perform(delete("/api/v1/player/account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + VALID_PASSWORD + "\"}"))
                .andExpect(status().is4xxClientError());
    }

    private UUID seedAttempt(UUID userId) {
        Instant now = Instant.now();
        PuzzleAttempt attempt = new PuzzleAttempt(
                UUID.randomUUID(), userId, missionId("CRYPTO_TRANSMISSION"), UUID.randomUUID(),
                PuzzleType.CIPHER, MissionDifficulty.EASY, 4242L, now, now.plusSeconds(240), 1);
        attempt.submit(com.cyberheist.puzzle.PuzzleAttemptStatus.SUCCEEDED, now.plusSeconds(30));
        puzzleRepository.saveAndFlush(attempt);
        return attempt.getId();
    }
}
