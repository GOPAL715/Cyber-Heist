package com.cyberheist.duel.dto;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import jakarta.validation.constraints.NotNull;

/**
 * Challenging a friend. The opponent is addressed by id (from the friends
 * list); type and difficulty are the challenger's choice of race terms,
 * validated against the same closed enums the catalogue uses.
 */
public record CreateDuelRequest(
        @NotNull(message = "Opponent is required") java.util.UUID opponentId,
        @NotNull(message = "Puzzle type is required") PuzzleType puzzleType,
        @NotNull(message = "Difficulty is required") MissionDifficulty difficulty
) {
}
