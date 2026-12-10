package com.cyberheist.friend;

import com.cyberheist.duel.dto.DuelSocketMessage;
import com.cyberheist.duel.ws.DuelSocketRegistry;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Tells a player's friends when they come online or go offline (Phase 14).
 *
 * <p>Presence is derived from live sockets, not stored: connecting (first
 * session) publishes {@code online=true}, the last disconnect publishes
 * {@code false}, both to accepted friends only. The friends list reads the
 * same registry for its snapshot, so the push and the pull always agree.
 * Best-effort like every broadcast here — presence is a convenience, never
 * a precondition for any transition.
 */
@Service
public class FriendPresenceService {

    private static final Logger log = LoggerFactory.getLogger(FriendPresenceService.class);

    private final FriendRequestRepository requests;
    private final DuelSocketRegistry registry;
    private final ObjectMapper objectMapper;

    public FriendPresenceService(FriendRequestRepository requests,
                                 DuelSocketRegistry registry,
                                 ObjectMapper objectMapper) {
        this.requests = requests;
        this.registry = registry;
        this.objectMapper = objectMapper;
    }

    public void publish(UUID userId, boolean online) {
        try {
            DuelSocketMessage message = new DuelSocketMessage(
                    "PRESENCE", null, null, null, null, null, userId, online);
            String json = objectMapper.writeValueAsString(message);
            for (FriendRequest row : requests.findAcceptedFor(userId)) {
                UUID other = row.getRequesterId().equals(userId) ? row.getAddresseeId() : row.getRequesterId();
                registry.sendToUser(other, json);
            }
        } catch (RuntimeException ex) {
            log.debug("Failed to publish presence for {}: {}", userId, ex.toString());
        }
    }
}
