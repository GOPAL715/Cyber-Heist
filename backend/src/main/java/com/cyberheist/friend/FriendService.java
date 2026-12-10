package com.cyberheist.friend;

import com.cyberheist.exception.ConflictException;
import com.cyberheist.friend.dto.FriendProfileResponse;
import com.cyberheist.friend.dto.FriendRequestResponse;
import com.cyberheist.friend.dto.FriendSummaryResponse;
import com.cyberheist.user.User;
import com.cyberheist.user.UserRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The friend graph: requests, acceptance, removal, and friend-only profiles.
 *
 * <h2>One row per pair</h2>
 * Friendship is an {@code ACCEPTED} row in either direction (see the V11
 * migration). The state machine here keeps it to a single row per unordered
 * pair: sending a request to someone who already asked you accepts their
 * row instead of creating a second one, and accepting a request deletes any
 * stray reverse row. Declined rows are kept and reopened if the same player
 * asks again with a fresh {@code PENDING}.
 *
 * <h2>Visibility</h2>
 * A request is only visible to its two parties: acting on someone else's
 * request id is a 404, not a 403, so ids cannot be probed for existence. A
 * profile is visible only to accepted friends; everyone else gets the same
 * 404 as a nonexistent player. Usernames are public (leaderboards show
 * them), so addressing requests by username reveals nothing new.
 */
@Service
public class FriendService {

    private final FriendRequestRepository requests;
    private final UserRepository users;
    private final JdbcTemplate jdbcTemplate;
    private final com.cyberheist.duel.ws.DuelSocketRegistry socketRegistry;

    public FriendService(FriendRequestRepository requests, UserRepository users, JdbcTemplate jdbcTemplate,
                         com.cyberheist.duel.ws.DuelSocketRegistry socketRegistry) {
        this.requests = requests;
        this.users = users;
        this.jdbcTemplate = jdbcTemplate;
        this.socketRegistry = socketRegistry;
    }

    /**
     * Sends (or re-sends) a friend request to the player with this username.
     *
     * <p>If that player already asked the caller, this accepts their request
     * instead — sending back is the natural "yes" — and returns it ACCEPTED.
     *
     * @throws FriendException     unknown/disabled username (404) or self-request (400)
     * @throws ConflictException   already friends, or a request is already pending
     */
    @Transactional
    public FriendRequestResponse sendRequest(UUID callerId, String username) {
        User addressee = users.findByUsernameIgnoreCase(username.trim())
                .filter(User::isEnabled)
                .orElseThrow(FriendException::playerNotFound);
        if (addressee.getId().equals(callerId)) {
            throw FriendException.selfRequest();
        }

        var reverse = requests.findByRequesterIdAndAddresseeId(addressee.getId(), callerId);
        if (reverse.isPresent()) {
            FriendRequest existing = reverse.get();
            if (existing.getStatus() == FriendRequestStatus.ACCEPTED) {
                throw new ConflictException("You are already friends with this player");
            }
            if (existing.getStatus() == FriendRequestStatus.PENDING) {
                existing.accept();
                FriendRequest saved = requests.save(existing);
                return view(saved);
            }
            // They declined the caller once; asking fresh is allowed to start
            // a new PENDING row in the other direction below.
        }

        var existing = requests.findByRequesterIdAndAddresseeId(callerId, addressee.getId());
        if (existing.isPresent()) {
            FriendRequest row = existing.get();
            if (row.getStatus() == FriendRequestStatus.ACCEPTED) {
                throw new ConflictException("You are already friends with this player");
            }
            if (row.getStatus() == FriendRequestStatus.PENDING) {
                throw new ConflictException("A friend request to this player is already pending");
            }
            row.reopen();
            return view(requests.save(row));
        }

        FriendRequest created = requests.save(new FriendRequest(UUID.randomUUID(), callerId, addressee.getId()));
        return view(created);
    }

    /** Pending requests addressed to the caller, newest first. */
    @Transactional(readOnly = true)
    public List<FriendRequestResponse> incoming(UUID userId) {
        return requests.findByAddresseeIdAndStatusOrderByCreatedAtDesc(userId, FriendRequestStatus.PENDING)
                .stream().map(this::view).toList();
    }

    /** Pending requests sent by the caller, newest first. */
    @Transactional(readOnly = true)
    public List<FriendRequestResponse> outgoing(UUID userId) {
        return requests.findByRequesterIdAndStatusOrderByCreatedAtDesc(userId, FriendRequestStatus.PENDING)
                .stream().map(this::view).toList();
    }

    /**
     * Accepts a pending request addressed to the caller.
     *
     * @throws FriendException 404 when the request is not the caller's to answer
     */
    @Transactional
    public FriendRequestResponse accept(UUID callerId, UUID requestId) {
        FriendRequest request = ownIncomingRequest(callerId, requestId);
        request.accept();
        FriendRequest saved = requests.save(request);
        // Collapse the pair to this one row, per the one-row-per-pair rule.
        requests.findByRequesterIdAndAddresseeId(request.getAddresseeId(), request.getRequesterId())
                .filter(other -> !other.getId().equals(request.getId()))
                .ifPresent(requests::delete);
        return view(saved);
    }

    /** Declines a pending request addressed to the caller. */
    @Transactional
    public FriendRequestResponse decline(UUID callerId, UUID requestId) {
        FriendRequest request = ownIncomingRequest(callerId, requestId);
        request.decline();
        return view(requests.save(request));
    }

    /** Accepted friends with headline stats, ordered by username. */
    @Transactional(readOnly = true)
    public List<FriendSummaryResponse> friends(UUID userId) {
        List<UUID> friendIds = acceptedFriendIds(userId);
        if (friendIds.isEmpty()) {
            return List.of();
        }
        return statsFor(friendIds).values().stream()
                .sorted(Comparator.comparing(FriendSummaryResponse::username))
                .toList();
    }

    /**
     * A friend's profile. Visible only when an accepted row links the pair.
     *
     * @throws FriendException 404 when the pair are not friends (or no such player)
     */
    @Transactional(readOnly = true)
    public FriendProfileResponse profile(UUID callerId, UUID targetUserId) {
        if (requests.findAcceptedBetween(callerId, targetUserId).isEmpty()) {
            throw FriendException.playerNotFound();
        }
        Map<UUID, FriendProfileResponse> stats = profileStatsFor(List.of(targetUserId));
        FriendProfileResponse profile = stats.get(targetUserId);
        if (profile == null) {
            throw FriendException.playerNotFound();
        }
        return profile;
    }

    /** Removes a friendship by deleting its accepted row. */
    @Transactional
    public void removeFriend(UUID callerId, UUID targetUserId) {
        FriendRequest row = requests.findAcceptedBetween(callerId, targetUserId)
                .orElseThrow(FriendException::playerNotFound);
        requests.delete(row);
    }

    // ------------------------------------------------------------------ internals

    private FriendRequest ownIncomingRequest(UUID callerId, UUID requestId) {
        FriendRequest request = requests.findById(requestId)
                .filter(row -> row.getAddresseeId().equals(callerId))
                .orElseThrow(FriendException::requestNotFound);
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw FriendException.notPending();
        }
        return request;
    }

    private List<UUID> acceptedFriendIds(UUID userId) {
        List<UUID> ids = new ArrayList<>();
        for (FriendRequest row : requests.findAcceptedFor(userId)) {
            ids.add(row.getRequesterId().equals(userId) ? row.getAddresseeId() : row.getRequesterId());
        }
        return ids;
    }

    private FriendRequestResponse view(FriendRequest request) {
        Map<UUID, String> names = usernamesOf(List.of(request.getRequesterId(), request.getAddresseeId()));
        return FriendRequestResponse.of(request,
                names.getOrDefault(request.getRequesterId(), "unknown"),
                names.getOrDefault(request.getAddresseeId(), "unknown"));
    }

    private Map<UUID, String> usernamesOf(Collection<UUID> userIds) {
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(userIds).forEach(user -> names.put(user.getId(), user.getUsername()));
        return names;
    }

    /** Headline stats for a set of players (same aggregates the leaderboards rank by). */
    private Map<UUID, FriendSummaryResponse> statsFor(Collection<UUID> userIds) {
        Map<UUID, FriendProfileResponse> profiles = profileStatsFor(userIds);
        Map<UUID, FriendSummaryResponse> summaries = new LinkedHashMap<>();
        profiles.forEach((id, profile) -> summaries.put(id, new FriendSummaryResponse(
                profile.userId(), profile.username(), profile.level(), profile.experience(),
                profile.coins(), profile.bossVictories(), profile.achievementsUnlocked(),
                socketRegistry.isOnline(profile.userId()), profile.title(), profile.avatarEmoji())));
        return summaries;
    }

    private Map<UUID, FriendProfileResponse> profileStatsFor(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(",", userIds.stream().map(id -> "?").toList());
        List<Object> args = new ArrayList<>(userIds);
        String sql = """
                SELECT p.user_id AS user_id, u.username AS username, p.level AS level,
                       p.experience AS experience, p.coins AS coins, u.created_at AS member_since,
                       p.title_code AS title_code, p.avatar_emoji AS avatar_emoji,
                       (SELECT COUNT(*) FROM boss_encounters b
                         WHERE b.user_id = p.user_id AND b.status = 'VICTORY') AS boss_victories,
                       (SELECT COUNT(*) FROM player_achievements pa
                         WHERE pa.user_id = p.user_id AND pa.unlocked = TRUE) AS achievements_unlocked
                FROM player_profiles p
                JOIN users u ON u.id = p.user_id
                WHERE p.user_id IN (%s)
                """.formatted(placeholders);

        Map<UUID, FriendProfileResponse> byId = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql, args.toArray())) {
            Map<String, Object> columns = new LinkedHashMap<>();
            row.forEach((key, value) -> columns.put(key.toLowerCase(Locale.ROOT), value));
            UUID id = columns.get("user_id") instanceof UUID uuid
                    ? uuid : UUID.fromString(String.valueOf(columns.get("user_id")));
            byId.put(id, new FriendProfileResponse(
                    id,
                    String.valueOf(columns.get("username")),
                    ((Number) columns.get("level")).intValue(),
                    ((Number) columns.get("experience")).longValue(),
                    ((Number) columns.get("coins")).longValue(),
                    ((Number) columns.get("boss_victories")).longValue(),
                    ((Number) columns.get("achievements_unlocked")).longValue(),
                    toInstant(columns.get("member_since")),
                    com.cyberheist.player.PlayerTitle.displayNameOf(
                            columns.get("title_code") == null ? null : String.valueOf(columns.get("title_code"))),
                    columns.get("avatar_emoji") == null ? null : String.valueOf(columns.get("avatar_emoji"))));
        }
        return byId;
    }

    /** TIMESTAMPTZ columns arrive as OffsetDateTime on PostgreSQL, Timestamp on H2. */
    private static java.time.Instant toInstant(Object value) {
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof java.time.OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        if (value instanceof java.time.Instant instant) {
            return instant;
        }
        return null;
    }
}
