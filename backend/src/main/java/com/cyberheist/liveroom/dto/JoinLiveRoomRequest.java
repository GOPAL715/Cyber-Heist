package com.cyberheist.liveroom.dto;

/** Joining a live room by its six-character code (Phase 124). */
public record JoinLiveRoomRequest(
        String code
) {
}
