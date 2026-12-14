package com.cyberheist.liveroom;

/** Lifecycle of a live room (Phase 124): lobby, running, or settled. */
public enum LiveRoomStatus {
    WAITING,
    ACTIVE,
    FINISHED
}
