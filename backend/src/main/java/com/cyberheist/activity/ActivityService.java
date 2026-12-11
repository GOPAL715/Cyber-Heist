package com.cyberheist.activity;

import com.cyberheist.activity.dto.ActivityFeedItemResponse;
import com.cyberheist.friend.FriendRequestRepository;
import com.cyberheist.friend.FriendRequestStatus;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records feed events and assembles a player's friends feed.
 *
 * <p>Recording is deliberately boring: the milestone service calls
 * {@link #record} for achievement unlocks and boss victories, and the
 * progression service calls it for level-ups — the three single doors those
 * events already pass through. This class owns the table and nothing else,
 * so no feature service needs to know a feed exists.
 *
 * <p>The friends feed itself is a read over current friendships: events
 * from anyone who is an accepted friend <em>now</em>. Unfriending a player
 * therefore also removes their history from the feed, which is the
 * behaviour a player-facing feed wants. The caller's own events are
 * excluded. Phase 20 adds the everyone feed beside it: the same recorded
 * public event summaries from every enabled account but the caller's, for
 * players with no friends yet and for browsing the wider circuit. Event
 * details are the frozen public summaries feeds already showed friends
 * (achievement names, bosses beaten, levels, duel wins, tournament
 * prizes) - no profile stats or account data rides along.
 *
 * <p>Retention is unbounded for now (see the V12 migration notes); the
 * limit clamps keep reads cheap regardless of table size.
 */
@Service
public class ActivityService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;

    private final ActivityEventRepository events;
    private final FriendRequestRepository friendRequests;
    private final JdbcTemplate jdbcTemplate;

    public ActivityService(ActivityEventRepository events,
                           FriendRequestRepository friendRequests,
                           JdbcTemplate jdbcTemplate) {
        this.events = events;
        this.friendRequests = friendRequests;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Records one feed event for a player. Runs in the caller's transaction. */
    @Transactional
    public void record(UUID userId, ActivityType type, String detail) {
        events.save(new ActivityEvent(UUID.randomUUID(), userId, type, detail));
    }

    /** The caller's friends' most recent activity, newest first. */
    @Transactional(readOnly = true)
    public List<ActivityFeedItemResponse> feedFor(UUID userId, int requestedLimit) {
        int limit = clampLimit(requestedLimit);
        List<UUID> friendIds = acceptedFriendIds(userId);
        if (friendIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", friendIds.stream().map(id -> "?").toList());
        List<Object> args = new ArrayList<>(friendIds);
        args.add(limit);
        String sql = """
                SELECT a.id AS id, a.user_id AS user_id, u.username AS username,
                       a.activity_type AS activity_type, a.detail AS detail, a.created_at AS created_at
                FROM activity_events a
                JOIN users u ON u.id = a.user_id
                WHERE a.user_id IN (%s)
                ORDER BY a.created_at DESC, a.id DESC
                LIMIT ?
                """.formatted(placeholders);
        return queryFeed(sql, args.toArray());
    }

    /**
     * Everyone's most recent public activity, newest first (Phase 20).
     * The caller's own events and disabled accounts' events are excluded;
     * no friendship is required or consulted.
     */
    @Transactional(readOnly = true)
    public List<ActivityFeedItemResponse> publicFeedFor(UUID callerUserId, int requestedLimit) {
        return publicFeedFor(callerUserId, requestedLimit, null, null);
    }

    /**
     * One page of the everyone feed (Phase 23), newest first. The cursor is
     * the last item of the previous page - its {@code (createdAt, id)} pair,
     * matching the feed ordering exactly - so paging is keyset-stable: new
     * events arriving at the head never shift, skip or duplicate rows in
     * pages already being walked, unlike OFFSET. Both halves are required
     * together; timestamps alone cannot order same-instant events.
     *
     * @throws ActivityException only one half of the cursor was supplied
     */
    @Transactional(readOnly = true)
    public List<ActivityFeedItemResponse> publicFeedFor(UUID callerUserId, int requestedLimit,
                                                        java.time.Instant beforeCreatedAt, UUID beforeId) {
        if ((beforeCreatedAt == null) != (beforeId == null)) {
            throw ActivityException.incompleteCursor();
        }
        String cursorPredicate = beforeCreatedAt == null ? "" :
                "AND (a.created_at < ? OR (a.created_at = ? AND a.id < ?)) ";
        String sql = """
                SELECT a.id AS id, a.user_id AS user_id, u.username AS username,
                       a.activity_type AS activity_type, a.detail AS detail, a.created_at AS created_at
                FROM activity_events a
                JOIN users u ON u.id = a.user_id
                WHERE a.user_id <> ? AND u.enabled = TRUE
                """ + cursorPredicate + """
                ORDER BY a.created_at DESC, a.id DESC
                LIMIT ?
                """;
        if (beforeCreatedAt == null) {
            return queryFeed(sql, callerUserId, clampLimit(requestedLimit));
        }
        var before = java.sql.Timestamp.from(beforeCreatedAt);
        return queryFeed(sql, callerUserId, before, before, beforeId, clampLimit(requestedLimit));
    }

    private List<ActivityFeedItemResponse> queryFeed(String sql, Object... args) {
        List<ActivityFeedItemResponse> feed = new ArrayList<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql, args)) {
            Map<String, Object> columns = new LinkedHashMap<>();
            row.forEach((key, value) -> columns.put(key.toLowerCase(Locale.ROOT), value));
            feed.add(new ActivityFeedItemResponse(
                    uuid(columns.get("id")),
                    uuid(columns.get("user_id")),
                    String.valueOf(columns.get("username")),
                    String.valueOf(columns.get("activity_type")),
                    String.valueOf(columns.get("detail")),
                    toInstant(columns.get("created_at"))));
        }
        return feed;
    }

    private static int clampLimit(int requestedLimit) {
        return requestedLimit <= 0 ? DEFAULT_LIMIT : Math.min(requestedLimit, MAX_LIMIT);
    }

    private List<UUID> acceptedFriendIds(UUID userId) {
        List<UUID> ids = new ArrayList<>();
        friendRequests.findByRequesterIdAndStatusOrderByCreatedAtDesc(userId, FriendRequestStatus.ACCEPTED)
                .forEach(row -> ids.add(row.getAddresseeId()));
        friendRequests.findByAddresseeIdAndStatusOrderByCreatedAtDesc(userId, FriendRequestStatus.ACCEPTED)
                .forEach(row -> ids.add(row.getRequesterId()));
        return ids;
    }

    private static UUID uuid(Object value) {
        return value instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(value));
    }

    private static Instant toInstant(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        return null;
    }
}
