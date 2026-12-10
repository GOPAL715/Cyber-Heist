package com.cyberheist.duel.ws;

import com.cyberheist.duel.DuelService;
import com.cyberheist.friend.FriendPresenceService;
import com.cyberheist.duel.dto.DuelPlayResponse;
import com.cyberheist.duel.dto.DuelResponse;
import com.cyberheist.duel.dto.DuelSocketMessage;
import com.cyberheist.duel.dto.DuelSubmitResponse;
import com.cyberheist.exception.ApiException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Realtime duel transport (Phase 13): a thin adapter over
 * {@link DuelService}. Every frame type maps to the same service calls the
 * REST endpoints make — {@code START} is the duel start, {@code SUBMIT} is
 * the duel submission, {@code SUBSCRIBE_DUEL} reads the duel — so realtime
 * and REST clients play under identical rules and the service remains the
 * only place rules live. The handler adds framing, per-session delivery of
 * the caller's own puzzle, and error translation to frames.
 */
@Component
public class DuelWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(DuelWebSocketHandler.class);

    private final DuelService duelService;
    private final DuelSocketRegistry registry;
    private final FriendPresenceService presence;
    private final ObjectMapper objectMapper;

    public DuelWebSocketHandler(DuelService duelService, DuelSocketRegistry registry,
                                FriendPresenceService presence, ObjectMapper objectMapper) {
        this.duelService = duelService;
        this.registry = registry;
        this.presence = presence;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        UUID userId = userIdOf(session);
        if (userId != null && registry.register(session, userId)) {
            presence.publish(userId, true);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID userId = userIdOf(session);
        boolean wentOffline = registry.unregister(session);
        if (wentOffline && userId != null) {
            presence.publish(userId, false);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        UUID userId = userIdOf(session);
        if (userId == null) {
            send(session, error(null, "Not authenticated"));
            return;
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(message.getPayload());
        } catch (RuntimeException ex) {
            send(session, error(null, "Malformed message"));
            return;
        }
        String type = root.path("type").asText("");
        UUID duelId = uuidOrNull(root.get("duelId"));
        try {
            switch (type) {
                case "SUBSCRIBE_DUEL" -> {
                    requireDuelId(duelId);
                    DuelPlayResponse play = duelService.get(userId, duelId);
                    registry.subscribe(session, duelId);
                    send(session, new DuelSocketMessage("DUEL_STATE", duelId, play.duel(), null, null, null));
                }
                case "START" -> {
                    requireDuelId(duelId);
                    DuelPlayResponse play = duelService.start(userId, duelId);
                    if (play.puzzle() != null) {
                        send(session, new DuelSocketMessage("PUZZLE", duelId, play.duel(), play.puzzle(), null, null));
                    } else {
                        send(session, new DuelSocketMessage("DUEL_STATE", duelId, play.duel(), null, null, null));
                    }
                }
                case "SUBMIT" -> {
                    requireDuelId(duelId);
                    UUID puzzleId = uuidOrNull(root.get("puzzleId"));
                    String answer = root.path("answer").asText(null);
                    if (puzzleId == null || answer == null || answer.isBlank()) {
                        send(session, error(duelId, "Missing puzzleId or answer"));
                        return;
                    }
                    DuelSubmitResponse result = duelService.submit(userId, duelId, puzzleId, answer);
                    send(session, new DuelSocketMessage("SUBMIT_RESULT", duelId, result.duel(), null, result.outcome(), null));
                }
                case "PING" -> send(session, new DuelSocketMessage("PONG", duelId, null, null, null, null));
                default -> send(session, error(duelId, "Unknown message type: " + type));
            }
        } catch (ApiException ex) {
            send(session, error(duelId, ex.getMessage()));
        } catch (RuntimeException ex) {
            log.warn("Duel socket handler failed for {}: {}", session.getId(), ex.toString());
            send(session, error(duelId, "Unexpected error"));
        }
    }

    private static void requireDuelId(UUID duelId) {
        if (duelId == null) {
            throw new IllegalArgumentException("Missing duelId");
        }
    }

    private static UUID userIdOf(WebSocketSession session) {
        Object value = session.getAttributes().get(DuelHandshakeInterceptor.USER_ID_ATTRIBUTE);
        return value instanceof UUID uuid ? uuid : null;
    }

    private static UUID uuidOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        try {
            return UUID.fromString(node.asText());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static DuelSocketMessage error(UUID duelId, String message) {
        return new DuelSocketMessage("ERROR", duelId, null, null, null, message);
    }

    private void send(WebSocketSession session, DuelSocketMessage message) {
        try {
            registry.send(session, objectMapper.writeValueAsString(message));
        } catch (RuntimeException ex) {
            log.debug("Failed to serialise duel socket frame: {}", ex.toString());
        }
    }
}
