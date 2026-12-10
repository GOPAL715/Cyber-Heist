package com.cyberheist.leaderboard;

import java.util.Locale;

/**
 * The ranked boards a player can view.
 *
 * <p>The board is a closed set parsed by {@link #parse(String)}: an unknown
 * name is a 400, never a fallback board or a caller-supplied ORDER BY. Each
 * board carries its own ranking expression, chosen here in code — the only
 * place ordering is defined — so nothing a client sends can reach the SQL
 * text beyond selecting one of these four constants.
 */
public enum LeaderboardBoard {

    /** Highest level, then most XP. */
    LEVEL("level", "level DESC, experience DESC, username ASC"),

    /** Richest players, then most XP. */
    COINS("coins", "coins DESC, experience DESC, username ASC"),

    /** Most boss victories, then highest level. */
    BOSSES("bosses", "boss_victories DESC, level DESC, experience DESC, username ASC"),

    /** Most achievements unlocked, then highest level. */
    ACHIEVEMENTS("achievements", "achievements_unlocked DESC, level DESC, experience DESC, username ASC");

    private final String pathValue;
    private final String orderBy;

    LeaderboardBoard(String pathValue, String orderBy) {
        this.pathValue = pathValue;
        this.orderBy = orderBy;
    }

    public String pathValue() {
        return pathValue;
    }

    /** SQL ORDER BY for this board's ranking; never derived from client input. */
    String orderBy() {
        return orderBy;
    }

    /** Resolves a path value case-insensitively, or rejects it as unknown. */
    public static LeaderboardBoard parse(String value) {
        if (value != null) {
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            for (LeaderboardBoard board : values()) {
                if (board.pathValue.equals(normalized)) {
                    return board;
                }
            }
        }
        throw new LeaderboardException("Unknown leaderboard: " + value);
    }
}
