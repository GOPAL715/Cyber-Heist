package com.cyberheist.player.dto;

import jakarta.validation.constraints.NotBlank;

/** Equipping a title by its code (the granting achievement's code). */
public record EquipTitleRequest(
        @NotBlank(message = "Title code is required") String code
) {
}
