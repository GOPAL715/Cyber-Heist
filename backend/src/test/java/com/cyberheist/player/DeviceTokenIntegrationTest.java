package com.cyberheist.player;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class DeviceTokenIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private DeviceTokenRepository deviceTokens;

    @Test
    @DisplayName("registering a push token stores it once, refreshes idempotently, and scopes it per account (Phase 128)")
    void registerRefreshAndScoping() throws Exception {
        String email = "device_owner@example.com";
        String token = signInNewPlayer("device_owner", email);
        UUID userId = userIdOf(email);

        postOk(token, Map.of("token", "fcm-token-aaa", "platform", "android"));
        assertThat(deviceTokens.countByUserId(userId)).isEqualTo(1);
        assertThat(deviceTokens.findByUserIdAndToken(userId, "fcm-token-aaa").orElseThrow().getPlatform())
                .isEqualTo("ANDROID");

        // Same token again (reinstall/rotation path): still one row, platform refreshed.
        postOk(token, Map.of("token", "fcm-token-aaa", "platform", "ios"));
        assertThat(deviceTokens.countByUserId(userId)).isEqualTo(1);
        assertThat(deviceTokens.findByUserIdAndToken(userId, "fcm-token-aaa").orElseThrow().getPlatform())
                .isEqualTo("IOS");

        // A shared device may carry a second account with the same token.
        String otherEmail = "device_other@example.com";
        String otherToken = signInNewPlayer("device_other", otherEmail);
        postOk(otherToken, Map.of("token", "fcm-token-aaa", "platform", "ANDROID"));
        assertThat(deviceTokens.countByUserId(userIdOf(otherEmail))).isEqualTo(1);
    }

    @Test
    @DisplayName("blank tokens are refused and registration requires authentication")
    void invalidAndUnauthenticated() throws Exception {
        String token = signInNewPlayer("device_blank", "device_blank@example.com");

        mockMvc.perform(post("/api/v1/player/devices")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"  \",\"platform\":\"ANDROID\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/player/devices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"fcm-x\",\"platform\":\"ANDROID\"}"))
                .andExpect(status().is4xxClientError());
    }

    private void postOk(String token, Map<String, String> body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/player/devices")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(result.getResponse().getContentAsString()).path("success").asBoolean())
                .isTrue();
    }
}
