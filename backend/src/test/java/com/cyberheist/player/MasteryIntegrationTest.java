package com.cyberheist.player;

import static org.assertj.core.api.Assertions.assertThat;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleType;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MasteryIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("a fresh player has zero mastery everywhere, every family listed (Phase 123)")
    void freshPlayerHasEmptyOverview() throws Exception {
        String token = signInNewPlayer("mastery_fresh", "mastery_fresh@example.com");

        JsonNode overview = getData(token, "/api/v1/player/mastery");

        assertThat(overview.path("overallMastery").asInt()).isZero();
        assertThat(overview.path("attemptedFamilies").asInt()).isZero();
        assertThat(overview.path("families")).hasSize(PuzzleType.values().length);
        for (JsonNode family : overview.path("families")) {
            assertThat(family.path("attempts").asLong()).isZero();
            assertThat(family.path("mastery").asInt()).isZero();
            assertThat(family.path("recommendedDifficulty").asText()).isEqualTo("EASY");
        }
    }

    @Test
    @DisplayName("seeded history derives weighted mastery, trend and recommendation per family")
    void seededHistoryDerivesMastery() throws Exception {
        String email = "mastery_seeded@example.com";
        String token = signInNewPlayer("mastery_seeded", email);
        UUID userId = userIdOf(email);
        UUID cipherMission = missionId("CRYPTO_TRANSMISSION");
        UUID sequenceMission = missionId("RECON_PERIMETER");

        Instant base = Instant.parse("2026-12-01T10:00:00Z");
        // CIPHER, all EASY (weight 1): older half 2/5 solved, newer half 5/5.
        boolean[] cipherOutcomes = {false, true, false, true, false, true, true, true, true, true};
        for (int i = 0; i < cipherOutcomes.length; i++) {
            seedAttempt(userId, cipherMission, PuzzleType.CIPHER, MissionDifficulty.EASY, i + 1,
                    cipherOutcomes[i] ? PuzzleAttemptStatus.SUCCEEDED : PuzzleAttemptStatus.FAILED,
                    base.plusSeconds(3600L * i));
        }
        // SEQUENCE: three failures - no trend signal yet.
        for (int i = 0; i < 3; i++) {
            seedAttempt(userId, sequenceMission, PuzzleType.SEQUENCE, MissionDifficulty.EASY, i + 1,
                    PuzzleAttemptStatus.FAILED, base.plusSeconds(3600L * (20 + i)));
        }

        JsonNode overview = getData(token, "/api/v1/player/mastery");

        // CIPHER: accuracy 7/10 = 0.7, volume factor 10/20 = 0.5 -> mastery 35.
        // SEQUENCE: accuracy 0 -> mastery 0. Overall = mean(35, 0) rounded = 18.
        assertThat(overview.path("overallMastery").asInt()).isEqualTo(18);
        assertThat(overview.path("attemptedFamilies").asInt()).isEqualTo(2);
        assertThat(overview.path("families")).hasSize(PuzzleType.values().length);

        JsonNode weakest = overview.path("families").get(0);
        assertThat(weakest.path("type").asText()).isEqualTo("SEQUENCE");
        assertThat(weakest.path("attempts").asLong()).isEqualTo(3);
        assertThat(weakest.path("solves").asLong()).isZero();
        assertThat(weakest.path("mastery").asInt()).isZero();
        assertThat(weakest.path("trend").asText()).isEqualTo("INSUFFICIENT_DATA");
        assertThat(weakest.path("recommendedDifficulty").asText()).isEqualTo("EASY");

        JsonNode cipher = overview.path("families").get(1);
        assertThat(cipher.path("type").asText()).isEqualTo("CIPHER");
        assertThat(cipher.path("label").asText()).isEqualTo("Cipher");
        assertThat(cipher.path("attempts").asLong()).isEqualTo(10);
        assertThat(cipher.path("solves").asLong()).isEqualTo(7);
        assertThat(cipher.path("mastery").asInt()).isEqualTo(35);
        assertThat(cipher.path("trend").asText()).isEqualTo("IMPROVING");
        assertThat(cipher.path("recommendedDifficulty").asText()).isEqualTo("MEDIUM");

        // Another player sees none of this history.
        String otherToken = signInNewPlayer("mastery_other", "mastery_other@example.com");
        JsonNode other = getData(otherToken, "/api/v1/player/mastery");
        assertThat(other.path("attemptedFamilies").asInt()).isZero();
        assertThat(other.path("overallMastery").asInt()).isZero();
    }

    private void seedAttempt(UUID userId, UUID missionId, PuzzleType type, MissionDifficulty difficulty,
                             int number, PuzzleAttemptStatus status, Instant submittedAt) {
        PuzzleAttempt attempt = new PuzzleAttempt(
                UUID.randomUUID(), userId, missionId, UUID.randomUUID(), type, difficulty,
                9000L + number, submittedAt.minusSeconds(60), submittedAt.plusSeconds(240), number);
        attempt.submit(status, submittedAt);
        puzzleRepository.saveAndFlush(attempt);
    }
}
