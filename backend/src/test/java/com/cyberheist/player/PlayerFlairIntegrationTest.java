package com.cyberheist.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

/**
 * Profile flair (Phase 16): titles are earned through achievements and
 * worn on the profile/leaderboards; avatars come from a fixed allowed set.
 * Neither can be minted by a request.
 */
class PlayerFlairIntegrationTest extends IntegrationTestSupport {

    private JsonNode flair(String token) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/flair", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode titleByCode(JsonNode flair, String code) {
        for (JsonNode title : flair.at("/titles")) {
            if (code.equals(title.at("/code").asText())) {
                return title;
            }
        }
        throw new IllegalStateException("title missing from catalogue: " + code);
    }

    @Test
    @DisplayName("a new player owns no titles and has the full catalogue locked")
    void initiallyNoTitlesOwned() throws Exception {
        String token = signInNewPlayer("flair_new", "flair_new@example.com");

        JsonNode flair = flair(token);
        assertThat(flair.at("/titles")).hasSize(8);
        for (JsonNode title : flair.at("/titles")) {
            assertThat(title.at("/owned").asBoolean()).isFalse();
            assertThat(title.at("/equipped").asBoolean()).isFalse();
        }
        assertThat(flair.at("/currentTitleCode").isMissingNode()
                || flair.at("/currentTitleCode").isNull()).isTrue();
        assertThat(flair.at("/avatarOptions").toString()).contains("🥷");
    }

    @Test
    @DisplayName("an earned title can be equipped and appears on profile and leaderboard")
    void earnedTitleCanBeEquippedAndShown() throws Exception {
        String email = "flair_earn@example.com";
        String token = signInNewPlayer("flair_earn", email);

        // Completing the first mission unlocks FIRST_STEPS.
        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);
        assertThat(titleByCode(flair(token), "FIRST_STEPS").at("/owned").asBoolean()).isTrue();

        mockMvc.perform(put("/api/v1/player/flair/title")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "FIRST_STEPS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentTitleCode").value("FIRST_STEPS"));

        mockMvc.perform(authGet("/api/v1/player/profile", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.titleCode").value("FIRST_STEPS"))
                .andExpect(jsonPath("$.data.titleName").value("Trailblazer"));

        String boardBody = mockMvc.perform(authGet("/api/v1/player/leaderboards/level", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(boardBody).at("/data/self/title").asText()).isEqualTo("Trailblazer");
    }

    @Test
    @DisplayName("unequipped, unknown titles are refused")
    void unearnedAndUnknownTitlesRejected() throws Exception {
        String token = signInNewPlayer("flair_lock", "flair_lock@example.com");

        mockMvc.perform(put("/api/v1/player/flair/title")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "LEGEND"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/player/flair/title")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", "NOT_A_TITLE"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("avatar choices are validated against the allowed set and can be cleared")
    void avatarLifecycle() throws Exception {
        String token = signInNewPlayer("flair_avatar", "flair_avatar@example.com");

        mockMvc.perform(put("/api/v1/player/avatar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("emoji", "🦊"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentAvatarEmoji").value("🦊"));

        mockMvc.perform(authGet("/api/v1/player/profile", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.avatarEmoji").value("🦊"));

        mockMvc.perform(put("/api/v1/player/avatar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("emoji", "🚀"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/v1/player/avatar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentAvatarEmoji").doesNotExist());
    }
}
