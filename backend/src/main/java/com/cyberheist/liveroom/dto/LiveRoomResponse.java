package com.cyberheist.liveroom.dto;

import com.cyberheist.puzzle.dto.PuzzleChallengeView;
import java.time.Instant;
import java.util.List;

/**
 * Full room state for one participant (Phase 124). The challenge is
 * the current question without its answer while the room runs, and
 * null in the lobby and after the finish.
 */
public record LiveRoomResponse(
        String code,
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
