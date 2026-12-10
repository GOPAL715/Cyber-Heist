package com.cyberheist.boss.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * A boss stage submission.
 *
 * <p>Deliberately two fields and no more. There is no damage, integrity, stage,
 * reward, XP, coin or energy field here, because a request DTO that can express
 * them is a request DTO somebody eventually will.
 *
 * <p>The answer is capped at the same 200 characters as a mission puzzle
 * submission, so a phase cannot be used as a place to write arbitrary data.
 */
public record BossStageSubmission(
        @NotNull(message = "puzzleId is required") UUID puzzleId,
        @NotNull(message = "answer is required")
        @Size(max = 200, message = "Answer must be at most 200 characters")
        String answer
) {
}