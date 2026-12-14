package com.cyberheist.player;

import com.cyberheist.user.User;
import com.cyberheist.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Permanent account deletion (Phase 129).
 *
 * <p>Both stores require a working in-app deletion path: the caller
 * re-authenticates with their password, then every row the account
 * owns is removed in dependency order and the user row itself goes
 * last (hosted live rooms and device tokens cascade from there).
 * Deletion is immediate and total - there is no soft-delete grace
 * period to resurrect from. Activity rows other players hold about
 * this account (their inboxes naming the display name) are their
 * data and are not rewritten.
 */
@Service
public class AccountDeletionService {

    /** Child-before-parent delete order; every statement is scoped to the one account. */
    private static final List<String> DELETE_BY_USER = List.of(
            "DELETE FROM puzzle_attempts WHERE user_id = ?",
            "DELETE FROM boss_encounters WHERE user_id = ?",
            "DELETE FROM mission_progress WHERE user_id = ?",
            "DELETE FROM daily_challenge_progress WHERE user_id = ?",
            "DELETE FROM player_daily_counters WHERE user_id = ?",
            "DELETE FROM player_achievements WHERE user_id = ?",
            "DELETE FROM streak_milestone_awards WHERE user_id = ?",
            "DELETE FROM player_streaks WHERE user_id = ?",
            "DELETE FROM player_inventory WHERE user_id = ?",
            "DELETE FROM player_equipment WHERE user_id = ?",
            "DELETE FROM player_skills WHERE user_id = ?",
            "DELETE FROM activity_events WHERE user_id = ?",
            "DELETE FROM tournament_prize_awards WHERE user_id = ?",
            "DELETE FROM matchmaking_queue WHERE user_id = ?",
            "DELETE FROM duels WHERE challenger_id = ? OR opponent_id = ?",
            "DELETE FROM friend_requests WHERE requester_id = ? OR addressee_id = ?",
            "DELETE FROM live_room_players WHERE user_id = ?",
            "DELETE FROM device_tokens WHERE user_id = ?",
            "DELETE FROM refresh_tokens WHERE user_id = ?",
            "DELETE FROM player_profiles WHERE user_id = ?",
            "DELETE FROM users WHERE id = ?"
    );

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    public AccountDeletionService(UserRepository users, PasswordEncoder passwordEncoder, JdbcTemplate jdbc) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
    }

    @Transactional
    public void deleteAccount(UUID userId, String rawPassword) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ProfileException("Account not found"));
        if (rawPassword == null || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw ProfileException.wrongPassword();
        }
        for (String sql : DELETE_BY_USER) {
            long parameters = sql.chars().filter(ch -> ch == '?').count();
            if (parameters == 1) {
                jdbc.update(sql, userId);
            } else {
                jdbc.update(sql, userId, userId);
            }
        }
    }
}
