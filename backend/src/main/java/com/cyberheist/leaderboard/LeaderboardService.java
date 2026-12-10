package com.cyberheist.leaderboard;

import com.cyberheist.leaderboard.dto.LeaderboardResponse;
import com.cyberheist.player.PlayerTitle;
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
 * Ranks every player on one board.
 *
 * <p>Everything shown is read from tables that already record real play —
 * profiles, boss encounters, achievements — so a board cannot be moved by
 * repeating a request, and there is no separate leaderboard state to drift
 * from the game state. The ranking itself is one window-function query per
 * board: {@code ROW_NUMBER()} over the board's ordering, filtered to the
 * top {@value #PAGE_SIZE} plus the caller's own row wherever it lands. That
 * inclusion is the whole point of computing ranks in SQL rather than paging
 * a list: a player ranked 4,000th still learns their exact rank without the
 * service transferring the whole table to find it.
 *
 * <p>The only dynamic part of the SQL is the board's own ORDER BY fragment,
 * taken from the {@link LeaderboardBoard} enum — never from client input.
 */
@Service
public class LeaderboardService {

    private static final int PAGE_SIZE = 50;

    private final JdbcTemplate jdbcTemplate;

    public LeaderboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * The board named by {@code board}, with the caller's own rank included.
     *
     * @throws LeaderboardException if the board name is not a known board
     */
    @Transactional(readOnly = true)
    public LeaderboardResponse leaderboard(String board, UUID callerUserId) {
        LeaderboardBoard parsed = LeaderboardBoard.parse(board);

        String sql = """
                WITH stats AS (
                    SELECT p.user_id AS user_id,
                           u.username AS username,
                           p.level AS level,
                           p.experience AS experience,
                           p.coins AS coins,
                           p.title_code AS title_code,
                           p.avatar_emoji AS avatar_emoji,
                           (SELECT COUNT(*) FROM boss_encounters b
                             WHERE b.user_id = p.user_id AND b.status = 'VICTORY') AS boss_victories,
                           (SELECT COUNT(*) FROM player_achievements pa
                             WHERE pa.user_id = p.user_id AND pa.unlocked = TRUE) AS achievements_unlocked
                    FROM player_profiles p
                    JOIN users u ON u.id = p.user_id
                ), ranked AS (
                    SELECT user_id, username, level, experience, coins,
                           boss_victories, achievements_unlocked, title_code, avatar_emoji,
                           ROW_NUMBER() OVER (ORDER BY %s) AS rnk
                    FROM stats
                )
                SELECT user_id, username, level, experience, coins,
                       boss_victories, achievements_unlocked, title_code, avatar_emoji, rnk
                FROM ranked
                WHERE rnk <= %d OR user_id = ?
                ORDER BY rnk
                """.formatted(parsed.orderBy(), PAGE_SIZE);

        List<LeaderboardResponse.Entry> entries = new ArrayList<>();
        LeaderboardResponse.Entry self = null;
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql, callerUserId)) {
            Map<String, Object> columns = lowerCasedKeys(row);
            LeaderboardResponse.Entry entry = new LeaderboardResponse.Entry(
                    number(columns.get("rnk")).longValue(),
                    uuid(columns.get("user_id")),
                    String.valueOf(columns.get("username")),
                    number(columns.get("level")).intValue(),
                    number(columns.get("experience")).longValue(),
                    number(columns.get("coins")).longValue(),
                    number(columns.get("boss_victories")).longValue(),
                    number(columns.get("achievements_unlocked")).longValue(),
                    PlayerTitle.displayNameOf(stringOrNull(columns.get("title_code"))),
                    stringOrNull(columns.get("avatar_emoji")));
            if (entry.rank() <= PAGE_SIZE) {
                entries.add(entry);
            }
            if (entry.userId().equals(callerUserId)) {
                self = entry;
            }
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM player_profiles", Long.class);
        return new LeaderboardResponse(parsed.pathValue(), entries, self, total == null ? 0 : total);
    }

    /** Column labels arrive lower-case from PostgreSQL and upper-case from H2. */
    private static Map<String, Object> lowerCasedKeys(Map<String, Object> row) {
        Map<String, Object> lowered = new LinkedHashMap<>();
        row.forEach((key, value) -> lowered.put(key.toLowerCase(Locale.ROOT), value));
        return lowered;
    }

    private static String stringOrNull(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Number number(Object value) {
        return value instanceof Number number ? number : Long.valueOf(String.valueOf(value));
    }

    private static UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(String.valueOf(value));
    }
}
