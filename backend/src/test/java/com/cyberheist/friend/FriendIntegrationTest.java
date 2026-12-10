package com.cyberheist.friend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Friend requests, acceptance, and friend-only profiles (Phase 10).
 *
 * <p>The rules under test are the pair-collapsing ones: one row per
 * unordered pair, sending back accepts, decline can be re-asked, and a
 * request or profile is invisible (404) to anyone who is not its addressee
 * or an accepted friend.
 */
class FriendIntegrationTest extends IntegrationTestSupport {

    private JsonNode sendOk(String token, String username) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/friends/requests", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private MvcResult sendExpecting(String token, String username, int expectedStatus) throws Exception {
        return mockMvc.perform(authPost("/api/v1/player/friends/requests", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", username))))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    private JsonNode list(String token, String path) throws Exception {
        String body = mockMvc.perform(authGet(path, token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private JsonNode acceptOk(String token, UUID requestId) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data");
    }

    private static List<String> usernamesOf(JsonNode rows, String field) {
        java.util.List<String> names = new java.util.ArrayList<>();
        rows.forEach(row -> names.add(row.at("/" + field).asText()));
        return names;
    }

    @Test
    @DisplayName("a request can be sent, seen by the addressee, and accepted into a friendship")
    void requestAndAcceptFlow() throws Exception {
        String aliceToken = signInNewPlayer("fr1_alice", "fr1_alice@example.com");
        String bobToken = signInNewPlayer("fr1_bob", "fr1_bob@example.com");

        JsonNode sent = sendOk(aliceToken, "fr1_bob");
        assertThat(sent.at("/status").asText()).isEqualTo("PENDING");
        assertThat(sent.at("/fromUsername").asText()).isEqualTo("fr1_alice");
        assertThat(sent.at("/toUsername").asText()).isEqualTo("fr1_bob");
        UUID requestId = UUID.fromString(sent.at("/id").asText());

        assertThat(usernamesOf(list(bobToken, "/api/v1/player/friends/requests/incoming"), "fromUsername"))
                .containsExactly("fr1_alice");
        assertThat(usernamesOf(list(aliceToken, "/api/v1/player/friends/requests/outgoing"), "toUsername"))
                .containsExactly("fr1_bob");

        JsonNode accepted = acceptOk(bobToken, requestId);
        assertThat(accepted.at("/status").asText()).isEqualTo("ACCEPTED");

        assertThat(usernamesOf(list(aliceToken, "/api/v1/player/friends"), "username"))
                .containsExactly("fr1_bob");
        assertThat(usernamesOf(list(bobToken, "/api/v1/player/friends"), "username"))
                .containsExactly("fr1_alice");

        // Already friends: sending again conflicts instead of duplicating.
        sendExpecting(aliceToken, "fr1_bob", 409);
    }

    @Test
    @DisplayName("a declined request can be sent again and becomes pending")
    void declineThenRerequest() throws Exception {
        String aliceToken = signInNewPlayer("fr2_alice", "fr2_alice@example.com");
        String bobToken = signInNewPlayer("fr2_bob", "fr2_bob@example.com");

        JsonNode sent = sendOk(aliceToken, "fr2_bob");
        UUID requestId = UUID.fromString(sent.at("/id").asText());

        String declinedBody = mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/decline", bobToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(declinedBody).at("/data/status").asText()).isEqualTo("DECLINED");
        assertThat(list(aliceToken, "/api/v1/player/friends/requests/outgoing")).isEmpty();

        JsonNode resent = sendOk(aliceToken, "fr2_bob");
        assertThat(resent.at("/status").asText()).isEqualTo("PENDING");
        assertThat(resent.at("/id").asText()).isEqualTo(requestId.toString());
    }

    @Test
    @DisplayName("sending back to a pending sender accepts their request")
    void reverseSendAutoAccepts() throws Exception {
        String aliceToken = signInNewPlayer("fr3_alice", "fr3_alice@example.com");
        String bobToken = signInNewPlayer("fr3_bob", "fr3_bob@example.com");
        sendOk(aliceToken, "fr3_bob");

        JsonNode response = sendOk(bobToken, "fr3_alice");
        assertThat(response.at("/status").asText()).isEqualTo("ACCEPTED");
        assertThat(response.at("/fromUsername").asText()).isEqualTo("fr3_alice");

        assertThat(usernamesOf(list(aliceToken, "/api/v1/player/friends"), "username"))
                .containsExactly("fr3_bob");
    }

    @Test
    @DisplayName("only the addressee can answer a request; others see it as not found")
    void onlyAddresseeCanAnswer() throws Exception {
        String aliceToken = signInNewPlayer("fr4_alice", "fr4_alice@example.com");
        String bobToken = signInNewPlayer("fr4_bob", "fr4_bob@example.com");
        String carolToken = signInNewPlayer("fr4_carol", "fr4_carol@example.com");
        UUID requestId = UUID.fromString(sendOk(aliceToken, "fr4_bob").at("/id").asText());

        // The sender cannot accept their own request, nor can a third party.
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", aliceToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", carolToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/decline", aliceToken))
                .andExpect(status().isNotFound());

        // Still pending for the real addressee.
        assertThat(list(bobToken, "/api/v1/player/friends/requests/incoming")).hasSize(1);
    }

    @Test
    @DisplayName("self, unknown and duplicate requests are rejected distinctly")
    void requestValidation() throws Exception {
        String aliceToken = signInNewPlayer("fr5_alice", "fr5_alice@example.com");
        signInNewPlayer("fr5_bob", "fr5_bob@example.com");

        sendExpecting(aliceToken, "fr5_alice", 400);
        sendExpecting(aliceToken, "no_such_player", 404);

        sendOk(aliceToken, "fr5_bob");
        sendExpecting(aliceToken, "fr5_bob", 409);
    }

    @Test
    @DisplayName("profiles are visible to friends only, and removal ends the friendship")
    void profileVisibilityAndRemoval() throws Exception {
        String aliceToken = signInNewPlayer("fr6_alice", "fr6_alice@example.com");
        String bobToken = signInNewPlayer("fr6_bob", "fr6_bob@example.com");
        UUID bobId = userIdOf("fr6_bob@example.com");

        mockMvc.perform(authGet("/api/v1/player/friends/" + bobId + "/profile", aliceToken))
                .andExpect(status().isNotFound());

        UUID requestId = UUID.fromString(sendOk(aliceToken, "fr6_bob").at("/id").asText());
        acceptOk(bobToken, requestId);

        String profileBody = mockMvc.perform(authGet("/api/v1/player/friends/" + bobId + "/profile", aliceToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode profile = objectMapper.readTree(profileBody).at("/data");
        assertThat(profile.at("/username").asText()).isEqualTo("fr6_bob");
        assertThat(profile.at("/level").asInt()).isEqualTo(1);
        assertThat(profile.at("/memberSince").isNull()).isFalse();

        mockMvc.perform(delete("/api/v1/player/friends/" + bobId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        assertThat(list(aliceToken, "/api/v1/player/friends")).isEmpty();
        assertThat(list(bobToken, "/api/v1/player/friends")).isEmpty();
        mockMvc.perform(authGet("/api/v1/player/friends/" + bobId + "/profile", aliceToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("friend endpoints require authentication")
    void endpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/player/friends"))
                .andExpect(status().isUnauthorized());
    }
}
