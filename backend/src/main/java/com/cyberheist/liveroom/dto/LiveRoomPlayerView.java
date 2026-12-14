package com.cyberheist.liveroom.dto;

import java.util.UUID;

/** One seat's standing in a live room (Phase 124). */
public record LiveRoomPlayerView(
        UUID userId,
        String displayName,
        int points,
        int correctCount,
        int answeredCount
) {
}
