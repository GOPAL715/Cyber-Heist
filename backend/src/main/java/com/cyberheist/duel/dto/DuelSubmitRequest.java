package com.cyberheist.duel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** One answer to one issued duel puzzle. Nothing else can be stated. */
public record DuelSubmitRequest(
        @NotNull(message = "Puzzle id is required") UUID puzzleId,
        @NotBlank(message = "Answer is required")
        @Size(max = 200, message = "Answer is too long")
        String answer
) {
}
