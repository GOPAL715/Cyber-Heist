package com.cyberheist.liveroom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class LiveRoomIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private LiveRoomRepository liveRooms;

    @Test
    @DisplayName("a two-player race scores, refuses duplicates, finishes and pays once (Phase 124)")
    void raceScoresAndPaysOnce() throws Exception {
        String hostEmail = "liveroom_host@example.com";
        String hostToken = signInNewPlayer("liveroom_host", hostEmail);
        String guestEmail = "liveroom_guest@example.com";
        String guestToken = signInNewPlayer("liveroom_guest", guestEmail);

        JsonNode created = postData(hostToken, "/api/v1/live-rooms",
                Map.of("difficulty", "EASY", "puzzleType", "SEQUENCE", "questionCount", 1));
        String code = created.path("code").asText();
        assertThat(code).hasSize(6);
        assertThat(created.path("status").asText()).isEqualTo("WAITING");
        assertThat(created.path("host").asBoolean()).isTrue();
        assertThat(created.path("hostUserId").asText()).isEqualTo(userIdOf(hostEmail).toString());
        assertThat(created.path("players")).hasSize(1);

        // Unknown codes are not found, and only the host may start the room.
        mockMvc.perform(post("/api/v1/live-rooms/join").header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ZZZZZZ\"}"))
                .andExpect(status().isNotFound());
        JsonNode joined = postData(guestToken, "/api/v1/live-rooms/join", Map.of("code", code));
        assertThat(joined.path("host").asBoolean()).isFalse();
        assertThat(joined.path("hostUserId").asText()).isEqualTo(userIdOf(hostEmail).toString());
        mockMvc.perform(post("/api/v1/live-rooms/" + code + "/start").header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isForbidden());

        long xpBefore = profileOf(hostEmail).getExperience();
        JsonNode started = postData(hostToken, "/api/v1/live-rooms/" + code + "/start", Map.of());
        assertThat(started.path("status").asText()).isEqualTo("ACTIVE");
        assertThat(started.path("challenge").isNull()).isFalse();
        assertThat(started.path("players")).hasSize(2);

        String answer = deriveAnswer(code);
        JsonNode hostResult = postData(hostToken, "/api/v1/live-rooms/" + code + "/submit", Map.of("answer", answer));
        assertThat(hostResult.path("correct").asBoolean()).isTrue();
        assertThat(hostResult.path("pointsAwarded").asInt()).isGreaterThanOrEqualTo(100);
        assertThat(hostResult.path("room").path("status").asText()).isEqualTo("ACTIVE");

        // A second submission to the same question is a free duplicate.
        JsonNode duplicate = postData(hostToken, "/api/v1/live-rooms/" + code + "/submit", Map.of("answer", answer));
        assertThat(duplicate.path("duplicate").asBoolean()).isTrue();
        assertThat(duplicate.path("pointsAwarded").asInt()).isZero();
        assertThat(duplicate.path("room").path("myAnsweredCount").asInt()).isEqualTo(1);

        JsonNode guestResult = postData(guestToken, "/api/v1/live-rooms/" + code + "/submit",
                Map.of("answer", "__wrong__"));
        assertThat(guestResult.path("correct").asBoolean()).isFalse();
        JsonNode finished = guestResult.path("room");
        assertThat(finished.path("status").asText()).isEqualTo("FINISHED");
        assertThat(finished.path("challenge").isNull() || finished.path("challenge").isMissingNode()).isTrue();
        assertThat(finished.path("players").get(0).path("displayName").asText()).isEqualTo("liveroom_host");
        assertThat(finished.path("players").get(0).path("points").asInt()).isGreaterThan(0);

        // Finishing paid the winner through the ordinary profile writers.
        assertThat(profileOf(hostEmail).getExperience()).isGreaterThan(xpBefore);

        // A finished room refuses late joins.
        String lateToken = signInNewPlayer("liveroom_late", "liveroom_late@example.com");
        mockMvc.perform(post("/api/v1/live-rooms/join").header("Authorization", "Bearer " + lateToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("the room advances only once everybody has answered, then the host can finish early")
    void roomAdvancesWhenComplete() throws Exception {
        String hostToken = signInNewPlayer("liveroom_advhost", "liveroom_advhost@example.com");
        String guestToken = signInNewPlayer("liveroom_advguest", "liveroom_advguest@example.com");

        JsonNode created = postData(hostToken, "/api/v1/live-rooms",
                Map.of("difficulty", "EASY", "puzzleType", "SEQUENCE", "questionCount", 2));
        String code = created.path("code").asText();
        postData(guestToken, "/api/v1/live-rooms/join", Map.of("code", code));
        postData(hostToken, "/api/v1/live-rooms/" + code + "/start", Map.of());

        postData(hostToken, "/api/v1/live-rooms/" + code + "/submit", Map.of("answer", deriveAnswer(code)));
        // Guest has not answered yet: still on question one.
        JsonNode midView = getData(guestToken, "/api/v1/live-rooms/" + code);
        assertThat(midView.path("currentQuestion").asInt()).isEqualTo(1);
        assertThat(midView.path("status").asText()).isEqualTo("ACTIVE");

        postData(guestToken, "/api/v1/live-rooms/" + code + "/submit", Map.of("answer", deriveAnswer(code)));
        JsonNode advanced = getData(hostToken, "/api/v1/live-rooms/" + code);
        assertThat(advanced.path("currentQuestion").asInt()).isEqualTo(2);
        assertThat(advanced.path("status").asText()).isEqualTo("ACTIVE");

        JsonNode finished = postData(hostToken, "/api/v1/live-rooms/" + code + "/finish", Map.of());
        assertThat(finished.path("status").asText()).isEqualTo("FINISHED");
    }

    /** The server's own answer for the room's live question, re-derived from its seed. */
    private String deriveAnswer(String code) {
        LiveRoom room = liveRooms.findByCode(code).orElseThrow();
        return puzzleService.regenerate(room.getPuzzleType(), room.getDifficulty(), room.getCurrentSeed())
                .challenge().expectedAnswer();
    }

    private JsonNode postData(String token, String url, Object body) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }
}
