package com.cyberheist.leaderboard.dto;

import java.util.List;
import java.util.UUID;

/**
 * One ranked board: the top entries, the caller's own standing, and the
 * total field size.
 *
 * <p>{@code self} is present whenever the caller has a profile (every
 * authenticated player does), even when their rank is beyond the displayed
 * top entries; {@code entries} only ever holds ranks 1..50. Ranks are
 * ordinal positions under the board's ordering (ties broken by the later
 * keys, ending at username), so every rank is unique.
 */
public record LeaderboardResponse(
        String board,
        List<Entry> entries,
        Entry self,
        long totalPlayers
) {

    public record Entry(
            long rank,
            UUID userId,
            String username,
            int level,
            long experience,
            long coins,
            long bossVictories,
            long achievementsUnlocked,
            String title,
            String avatarEmoji
    ) {
    }
}
