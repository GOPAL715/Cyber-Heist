package com.cyberheist.duel.dto;

import com.cyberheist.puzzle.dto.PuzzleChallengeView;
import java.util.UUID;

/**
 * One WebSocket frame in either direction (Phase 13 realtime duels).
 *
 * <p>Client to server: {@code SUBSCRIBE_DUEL}, {@code START}, {@code SUBMIT}
 * (with {@code puzzleId}/{@code answer} in the raw JSON the handler reads),
 * {@code PING}. Server to client: {@code DUEL_STATE} (the personalized duel
 * view), {@code PUZZLE} (the caller's live challenge), {@code SUBMIT_RESULT}
 * (with {@code outcome}), {@code PONG}, {@code ERROR} (with {@code message}).
 */
public record DuelSocketMessage(
        String type,
        UUID duelId,
        DuelResponse duel,
        PuzzleChallengeView puzzle,
        String outcome,
        String message,
        UUID userId,
        Boolean online
) {
    public DuelSocketMessage(String type, UUID duelId, DuelResponse duel,
                             PuzzleChallengeView puzzle, String outcome, String message) {
        this(type, duelId, duel, puzzle, outcome, message, null, null);
    }
}
