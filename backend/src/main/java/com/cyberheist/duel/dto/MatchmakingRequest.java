package com.cyberheist.duel.dto;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import jakarta.validation.constraints.NotNull;

/** The terms to search on: an exact type and difficulty pair. */
public record MatchmakingRequest(
        @NotNull(message = "Puzzle type is required") PuzzleType puzzleType,
        @NotNull(message = "Difficulty is required") MissionDifficulty difficulty
) {
}
