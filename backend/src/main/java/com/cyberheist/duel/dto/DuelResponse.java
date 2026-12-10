package com.cyberheist.duel.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * A duel as one participant sees it.
 *
 * <p>Attempt states are per-side: the caller's own status and elapsed time,
 * and the opponent's status/elapsed only — never the opponent's puzzle.
 * {@code myAttemptStatus} is null before the caller's first start;
 * {@code opponentAttemptStatus} reads {@code NOT_STARTED} until they do.
 */
public record DuelResponse(
        UUID id,
        UUID challengerId,
        String challengerUsername,
        UUID opponentId,
        String opponentUsername,
        String puzzleType,
        String difficulty,
        String status,
        String winnerUsername,
        Instant createdAt,
        Instant activatedAt,
        Instant completedAt,
        String myAttemptStatus,
        Long myElapsedSeconds,
        String opponentAttemptStatus,
        Long opponentElapsedSeconds
) {
}
