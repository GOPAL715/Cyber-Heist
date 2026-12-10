package com.cyberheist.friend.dto;

import java.util.UUID;

/** A friend's headline standing, as shown in the friends list. */
public record FriendSummaryResponse(
        UUID userId,
        String username,
        int level,
        long experience,
        long coins,
        long bossVictories,
        long achievementsUnlocked,
        boolean online,
        String title,
        String avatarEmoji
) {
}
