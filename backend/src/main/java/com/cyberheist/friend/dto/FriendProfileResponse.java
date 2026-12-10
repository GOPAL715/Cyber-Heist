package com.cyberheist.friend.dto;

import java.time.Instant;
import java.util.UUID;

/** A friend's profile, visible only to players who are friends with them. */
public record FriendProfileResponse(
        UUID userId,
        String username,
        int level,
        long experience,
        long coins,
        long bossVictories,
        long achievementsUnlocked,
        Instant memberSince,
        String title,
        String avatarEmoji
) {
}
