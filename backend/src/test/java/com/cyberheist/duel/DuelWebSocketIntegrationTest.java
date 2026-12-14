package com.cyberheist.duel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

/**
 * Realtime duels over real sockets (Phase 13): the full race — subscribe,
 * start, submit — is driven frame by frame against a live server, because
 * the transport itself (handshake auth, per-session delivery, broadcasts)
 * is the thing under test. REST setup (users, friendship, challenge) uses
 * the usual MockMvc helpers; the race itself never leaves the socket.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DuelWebSocketIntegrationTest extends IntegrationTestSupport {

    @LocalServerPort
    private int port;

    /** Collects}\, in order, every text frame the server sends on one socket. */
    private static final class CollectingListener implements WebSocket.Listener {
        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final StringBuilder current = new StringBuilder();

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            current.append(data);
            if (last) {
                messages.offer(current.toString());
                current.setLength(0);
            }
            webSocket.request(1);
            return null;
        }
    }

    private record Socket(WebSocket webSocket, CollectingListener listener) {
    }

    private Socket connect(String token) throws Exception {
        CollectingListener listener = new CollectingListener();
        WebSocket webSocket = HttpClient.newHttpClient().newWebSocketBuilder()
                .header("Authorization", "Bearer " + token)
                .buildAsync(URI.create("ws://localhost:" + port + "/api/v1/ws/duels"), listener)
                .join();
        return new Socket(webSocket, listener);
    }

    private JsonNode nextFrame(Socket socket, String description) throws Exception {
        String raw = socket.listener().messages.poll(20, TimeUnit.SECONDS);
        assertThat(raw).as("waiting for %s frame", description).isNotNull();
        return objectMapper.readTree(raw);
    }

    /** Drains broadcast frames until one of the wanted type arrives (broadcasts can overtake replies). */
    private JsonNode nextOfType(Socket socket, String type) throws Exception {
        JsonNode frame = nextFrame(socket, type);
        while (!type.equals(frame.at("/type").asText())) {
            frame = nextFrame(socket, type);
        }
        return frame;
    }

    private void send(Socket socket, Map<String, Object> frame) {
        socket.webSocket().sendText(objectMapper.writeValueAsString(frame), true).join();
    }

    private JsonNode befriendAndDuel(String aliceToken, String bobToken, String bobEmail, String bobUsername) throws Exception {
        String sentBody = mockMvc.perform(authPost("/api/v1/player/friends/requests", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", bobUsername))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID requestId = UUID.fromString(objectMapper.readTree(sentBody).at("/data/id").asText());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", bobToken))
                .andExpect(status().isOk());

        String duelBody = mockMvc.perform(authPost("/api/v1/player/duels", aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "opponentId", userIdOf(bobEmail).toString(),
                                "puzzleType", "TIMED",
                                "difficulty", "EASY"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode duel = objectMapper.readTree(duelBody).at("/data");
        mockMvc.perform(authPost("/api/v1/player/duels/" + duel.at("/id").asText() + "/accept", bobToken))
                .andExpect(status().isOk());
        return duel;
    }

    @Test
    @DisplayName("a full race plays out over the socket: start, submit, broadcast, decision")
    void realtimeRaceCompletesOverSocket() throws Exception {
        String aliceToken = signInNewPlayer("ws_alice", "ws_alice@example.com");
        String bobToken = signInNewPlayer("ws_bob", "ws_bob@example.com");
        JsonNode duel = befriendAndDuel(aliceToken, bobToken, "ws_bob@example.com", "ws_bob");
        String duelId = duel.at("/id").asText();

        Socket alice = connect(aliceToken);
        Socket bob = connect(bobToken);
        try {
            // Alice subscribes and starts her side.
            send(alice, Map.of("type", "SUBSCRIBE_DUEL", "duelId", duelId));
            // Bob's PRESENCE frame may land first; drain to the state reply.
            JsonNode aliceState = nextOfType(alice, "DUEL_STATE");
            assertThat(aliceState.at("/type").asText()).isEqualTo("DUEL_STATE");
            assertThat(aliceState.at("/duel/status").asText()).isEqualTo("ACTIVE");

            send(alice, Map.of("type", "START", "duelId", duelId));
            // The START broadcast (DUEL_STATE) can land before the PUZZLE reply.
            JsonNode alicePuzzle = nextFrame(alice, "PUZZLE for alice");
            while (!"PUZZLE".equals(alicePuzzle.at("/type").asText())) {
                alicePuzzle = nextFrame(alice, "PUZZLE for alice");
            }
            String alicePuzzleId = alicePuzzle.at("/puzzle/puzzleId").asText();
            String aliceCode = alicePuzzle.at("/puzzle/sequence/0").asText();

            // Bob starts his side and gets his own, different puzzle.
            send(bob, Map.of("type", "SUBSCRIBE_DUEL", "duelId", duelId));
            nextFrame(bob, "DUEL_STATE for bob");
            send(bob, Map.of("type", "START", "duelId", duelId));
            JsonNode bobPuzzle = nextFrame(bob, "PUZZLE for bob");
            while (!"PUZZLE".equals(bobPuzzle.at("/type").asText())) {
                bobPuzzle = nextFrame(bob, "PUZZLE for bob");
            }
            String bobPuzzleId = bobPuzzle.at("/puzzle/puzzleId").asText();
            String bobCode = bobPuzzle.at("/puzzle/sequence/0").asText();
            assertThat(bobPuzzleId).isNotEqualTo(alicePuzzleId);

            // Alice answers correctly first: she waits, Bob is told her attempt succeeded.
            send(alice, Map.of("type", "SUBMIT", "duelId", duelId, "puzzleId", alicePuzzleId, "answer", aliceCode));
            JsonNode aliceResult = nextOfType(alice, "SUBMIT_RESULT");
            assertThat(aliceResult.at("/type").asText()).isEqualTo("SUBMIT_RESULT");
            assertThat(aliceResult.at("/outcome").asText()).isEqualTo("WAITING_FOR_OPPONENT");

            JsonNode bobSeesAlice = nextFrame(bob, "DUEL_STATE broadcast to bob");
            // Bob first got his own DUEL_STATE from her START broadcast earlier in the
            // queue; drain until the state shows Alice's attempt succeeded.
            while (!"SUCCEEDED".equals(bobSeesAlice.at("/duel/opponentAttemptStatus").asText())) {
                bobSeesAlice = nextFrame(bob, "DUEL_STATE broadcast to bob");
            }

            // Bob answers correctly too: the duel decides on elapsed time, broadcast to both.
            send(bob, Map.of("type", "SUBMIT", "duelId", duelId, "puzzleId", bobPuzzleId, "answer", bobCode));
            JsonNode bobResult = nextOfType(bob, "SUBMIT_RESULT");
            assertThat(bobResult.at("/duel/status").asText()).isEqualTo("COMPLETED");
            // Whole-second elapsed times can tie (a draw, winner absent) when both
            // sides answer inside the same second; either way both frames must agree.
            assertThat(bobResult.at("/duel/winnerUsername").asText()).isIn("ws_alice", "ws_bob", "");

            // Alice receives the deciding broadcast as well.
            JsonNode aliceFinal = aliceResult;
            while (!"COMPLETED".equals(aliceFinal.at("/duel/status").asText())) {
                aliceFinal = nextFrame(alice, "final DUEL_STATE for alice");
            }
            assertThat(aliceFinal.at("/duel/winnerUsername").asText())
                    .isEqualTo(bobResult.at("/duel/winnerUsername").asText());
        } finally {
            alice.webSocket().sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
            bob.webSocket().sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
        }
    }

    @Test
    @DisplayName("a browser-style subprotocol handshake is negotiated (token echoed back)")
    void browserSubprotocolHandshakeIsNegotiated() throws Exception {
        String token = signInNewPlayer("ws_browser", "ws_browser@example.com");
        WebSocket webSocket = HttpClient.newHttpClient().newWebSocketBuilder()
                .subprotocols(token)
                .buildAsync(URI.create("ws://localhost:" + port + "/api/v1/ws/duels"),
                        new CollectingListener())
                .join();
        try {
            assertThat(webSocket.getSubprotocol()).isEqualTo(token);
        } finally {
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
        }
    }

    @Test
    @DisplayName("an unauthenticated handshake is refused")
    void unauthenticatedHandshakeRefused() {
        assertThrows(Exception.class, () -> HttpClient.newHttpClient().newWebSocketBuilder()
                .buildAsync(URI.create("ws://localhost:" + port + "/api/v1/ws/duels"),
                        new CollectingListener())
                .join());
    }

    @Test
    @DisplayName("a non-participant subscribing to a duel gets an error frame")
    void nonParticipantSubscribeRejected() throws Exception {
        String aliceToken = signInNewPlayer("wsx_alice", "wsx_alice@example.com");
        String bobToken = signInNewPlayer("wsx_bob", "wsx_bob@example.com");
        String carolToken = signInNewPlayer("wsx_carol", "wsx_carol@example.com");
        JsonNode duel = befriendAndDuel(aliceToken, bobToken, "wsx_bob@example.com", "wsx_bob");

        Socket carol = connect(carolToken);
        try {
            send(carol, Map.of("type", "SUBSCRIBE_DUEL", "duelId", duel.at("/id").asText()));
            JsonNode frame = nextFrame(carol, "ERROR frame");
            assertThat(frame.at("/type").asText()).isEqualTo("ERROR");
            assertThat(frame.at("/message").asText()).contains("not found");
        } finally {
            carol.webSocket().sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
        }
    }

    @Test
    @DisplayName("friends receive presence transitions when a friend connects and disconnects")
    void presenceTransitionsBroadcastToFriends() throws Exception {
        String aliceToken = signInNewPlayer("pres_a", "pres_a@example.com");
        String bobToken = signInNewPlayer("pres_b", "pres_b@example.com");
        UUID bobId = userIdOf("pres_b@example.com");

        String sentBody = mockMvc.perform(authPost("/api/v1/player/friends/requests", aliceToken)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", "pres_b"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID requestId = UUID.fromString(objectMapper.readTree(sentBody).at("/data/id").asText());
        mockMvc.perform(authPost("/api/v1/player/friends/requests/" + requestId + "/accept", bobToken))
                .andExpect(status().isOk());

        Socket alice = connect(aliceToken);
        try {
            Socket bob = connect(bobToken);
            JsonNode frame = nextFrame(alice, "PRESENCE online for bob");
            while (!("PRESENCE".equals(frame.at("/type").asText())
                    && bobId.toString().equals(frame.at("/userId").asText()))) {
                frame = nextFrame(alice, "PRESENCE online for bob");
            }
            assertThat(frame.at("/online").asBoolean()).isTrue();

            // The REST friends list agrees while bob is connected.
            String friendsBody = mockMvc.perform(authGet("/api/v1/player/friends", aliceToken))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            JsonNode bobEntry = null;
            for (JsonNode friend : objectMapper.readTree(friendsBody).at("/data")) {
                if (bobId.toString().equals(friend.at("/userId").asText())) {
                    bobEntry = friend;
                }
            }
            assertThat(bobEntry).isNotNull();
            assertThat(bobEntry.at("/online").asBoolean()).isTrue();

            bob.webSocket().sendClose(WebSocket.NORMAL_CLOSURE, "done").join();

            frame = nextFrame(alice, "PRESENCE offline for bob");
            while (!("PRESENCE".equals(frame.at("/type").asText())
                    && bobId.toString().equals(frame.at("/userId").asText())
                    && !frame.at("/online").asBoolean())) {
                frame = nextFrame(alice, "PRESENCE offline for bob");
            }
            assertThat(frame.at("/online").asBoolean()).isFalse();
        } finally {
            alice.webSocket().sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
        }
    }
}
