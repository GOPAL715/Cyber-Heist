package com.cyberheist.liveroom.dto;

import com.cyberheist.puzzle.dto.PuzzleChallengeView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Full room state for one participant (Phase 124). The challenge is
 * the current question without its answer while the room runs, and
 * null in the lobby and after the finish. The host fields let the
 * client show start/finish controls only to the seat allowed to use
 * them (Phase 130); the server still enforces both operations.
 */
public record LiveRoomResponse(
        String code,
        UUID hostUserId,
        boolean host,
        String status,
        String puzzleType,
        String difficulty,
        int questionCount,
        int currentQuestion,
        Instant questionExpiresAt,
        PuzzleChallengeView challenge,
        List<LiveRoomPlayerView> players,
        boolean answeredCurrent,
        int myPoints,
        int myCorrectCount,
        int myAnsweredCount
) {
}
