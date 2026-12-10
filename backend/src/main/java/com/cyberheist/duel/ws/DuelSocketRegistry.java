package com.cyberheist.duel.ws;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * Live duel sockets: who is connected, and who is watching which duel.
 *
 * <p>Single-instance state by design (there is no broker in this
 * deployment): with more than one backend instance, duel broadcasts would
 * need a pub/sub bridge — the registry is the one place that seam lives,
 * and the REST duel flow remains fully functional without it because
 * broadcasts are best-effort notifications on top of the same service
 * transitions, never the source of truth.
 */
@Component
public class DuelSocketRegistry {

    private static final Logger log = LoggerFactory.getLogger(DuelSocketRegistry.class);

    private final Map<UUID, Set<WebSocketSession>> sessionsByUser = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, Set<UUID>> duelsBySession = new ConcurrentHashMap<>();

    /** Registers a freshly authenticated connection. */
    public void register(WebSocketSession session, UUID userId) {
        sessionsByUser.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(session);
        duelsBySession.computeIfAbsent(session, key -> ConcurrentHashMap.newKeySet());
    }

    /** Marks a session as watching a duel (its broadcasts reach it from now on). */
    public void subscribe(WebSocketSession session, UUID duelId) {
        duelsBySession.computeIfAbsent(session, key -> ConcurrentHashMap.newKeySet()).add(duelId);
    }

    /** Drops every trace of a closed connection. */
    public void unregister(WebSocketSession session) {
        sessionsByUser.values().forEach(sessions -> sessions.remove(session));
        duelsBySession.remove(session);
    }

    /** All sessions watching either seat of a duel is the caller's concern; this is per-user delivery. */
    public void sendToUser(UUID userId, String json) {
        Set<WebSocketSession> sessions = sessionsByUser.getOrDefault(userId, Set.of());
        for (WebSocketSession session : new ArrayList<>(sessions)) {
            send(session, json);
        }
    }

    /** Sends one frame, synchronised per session (WebSocketSession sends are not thread-safe). */
    public void send(WebSocketSession session, String json) {
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (IOException ex) {
            log.debug("Failed to send duel socket frame to {}: {}", session.getId(), ex.toString());
        }
    }

    /** Sessions currently subscribed to a duel (diagnostics/tests). */
    public List<WebSocketSession> sessionsForDuel(UUID duelId) {
        List<WebSocketSession> result = new ArrayList<>();
        duelsBySession.forEach((session, duelIds) -> {
            if (duelIds.contains(duelId)) {
                result.add(session);
            }
        });
        return result;
    }
}
