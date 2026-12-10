package com.cyberheist.duel.dto;

import com.cyberheist.puzzle.dto.PuzzleChallengeView;

/** Duel state plus the caller's live puzzle, when they have one to play. */
public record DuelPlayResponse(
        DuelResponse duel,
        PuzzleChallengeView puzzle
) {
}
