package com.cyberheist.liveroom.dto;

/**
 * Outcome of one submission (Phase 124). A duplicate submission to
 * the same question reports {@code duplicate} with no points, so a
 * retry or double-click can never farm speed bonuses.
 */
public record SubmitLiveRoomResult(
        boolean correct,
        int pointsAwarded,
        boolean duplicate,
        LiveRoomResponse room
) {
}
