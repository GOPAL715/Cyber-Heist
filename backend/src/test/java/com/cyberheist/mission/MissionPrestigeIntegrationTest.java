package com.cyberheist.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.puzzle.PuzzleAttempt;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Prestige mission reruns (Phase 31): a completed mission can be replayed
 * at tiers 1..3, each generated that many difficulty tiers up and paying
 * (2 + tier) / 2 times the catalogue reward. The ladder is earned from
 * the progress row's own completion tiers - stating a tier the server
 * cannot prove is a 400 before any energy is charged.
 */
class MissionPrestigeIntegrationTest extends IntegrationTestSupport {

    private JsonNode startPrestige(String token, UUID missionId, int tier) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/missions/" + missionId + "/start", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("prestigeLevel", tier))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data");
    }

    private MvcResult startPrestigeExpectingFailure(String token, UUID missionId, int tier) throws Exception {
        return mockMvc.perform(authPost("/api/v1/player/missions/" + missionId + "/start", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("prestigeLevel", tier))))
                .andReturn();
    }

    @Test
    @DisplayName("prestige tiers unlock up the ladder, bump difficulty and scale the payout")
    void prestigeLadder() throws Exception {
        String email = "prestige_mission@example.com";
        String token = signInNewPlayer("prestige_mission", email);
        UUID missionId = missionId("RECON_PERIMETER"); // EASY, 50 XP / 25 coins

        // Before any completion, prestige is locked - and costs nothing.
        int energyBefore = profileOf(email).getEnergy();
        MvcResult locked = startPrestigeExpectingFailure(token, missionId, 1);
        assertThat(locked.getResponse().getStatus()).isEqualTo(400);
        assertThat(locked.getResponse().getContentAsString())
                .contains("Prestige reruns unlock after completing this mission first");
        assertThat(profileOf(email).getEnergy()).isEqualTo(energyBefore);

        // Normal completion first.
        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);

        // A bodiless start is still refused as already completed...
        mockMvc.perform(authPost("/api/v1/player/missions/" + missionId + "/start", token))
                .andExpect(status().isConflict());

        // ...tier 2 needs a tier-1 completion, and tier 4 does not exist.
        assertThat(startPrestigeExpectingFailure(token, missionId, 2).getResponse().getStatus())
                .isEqualTo(400);
        assertThat(startPrestigeExpectingFailure(token, missionId, 4).getResponse().getStatus())
                .isEqualTo(400);

        // Tier 1: EASY bumps to MEDIUM, payout 1.5x (50 -> 75 XP, 25 -> 37 coins).
        setEnergy(email, 100);
        JsonNode tier1 = startPrestige(token, missionId, 1);
        assertThat(tier1.path("prestigeLevel").asInt()).isEqualTo(1);
        PuzzleAttempt tier1Puzzle = latestPuzzle(email, missionId);
        assertThat(tier1Puzzle.getDifficulty()).isEqualTo(MissionDifficulty.MEDIUM);
        assertThat(tier1Puzzle.getPrestigeLevel()).isEqualTo(1);

        JsonNode solved1 = submitPuzzle(token, missionId,
                tier1Puzzle.getPuzzleId(), correctAnswerFor(tier1Puzzle));
        assertThat(solved1.path("outcome").asText()).isEqualTo("SOLVED");
        assertThat(solved1.path("rewards").path("experience").asLong()).isEqualTo(75);
        assertThat(solved1.path("rewards").path("coins").asLong()).isEqualTo(37);

        JsonNode progress = getData(token, "/api/v1/player/missions/" + missionId + "/progress");
        assertThat(progress.path("prestigeLevel").asInt()).isEqualTo(1);
        JsonNode mission = getData(token, "/api/v1/player/missions/" + missionId);
        assertThat(mission.path("prestigeLevel").asInt()).isEqualTo(1);
        assertThat(mission.path("prestigeTierUnlocked").asInt()).isEqualTo(2);

        // Tier 2: bumps to HARD, pays 2x (50 -> 100 XP, 25 -> 50 coins).
        setEnergy(email, 100);
        JsonNode tier2 = startPrestige(token, missionId, 2);
        assertThat(tier2.path("prestigeLevel").asInt()).isEqualTo(2);
        PuzzleAttempt tier2Puzzle = latestPuzzle(email, missionId);
        assertThat(tier2Puzzle.getDifficulty()).isEqualTo(MissionDifficulty.HARD);

        JsonNode solved2 = submitPuzzle(token, missionId,
                tier2Puzzle.getPuzzleId(), correctAnswerFor(tier2Puzzle));
        assertThat(solved2.path("rewards").path("experience").asLong()).isEqualTo(100);
        assertThat(solved2.path("rewards").path("coins").asLong()).isEqualTo(50);

        // The ladder top is now unlocked, and tier 2 itself can be rerun.
        assertThat(getData(token, "/api/v1/player/missions/" + missionId)
                .path("prestigeTierUnlocked").asInt()).isEqualTo(3);
        setEnergy(email, 100);
        assertThat(startPrestige(token, missionId, 2).path("prestigeLevel").asInt()).isEqualTo(2);
    }
}
