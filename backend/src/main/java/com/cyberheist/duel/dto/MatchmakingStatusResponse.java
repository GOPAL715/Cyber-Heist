package com.cyberheist.duel.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * The caller's matchmaking state after an enter/poll/cancel.
 *
 * <p>{@code WAITING} carries the terms being searched; {@code MATCHED}
 * carries the duel to open; {@code IDLE} means no queue entry;
 * {@code TIMEOUT} means a stale search was just expired by this call.
 */
public record MatchmakingStatusResponse(
        String state,
        UUID duelId,
        String puzzleType,
        String difficulty,
        Instant waitingSince
) {
}
