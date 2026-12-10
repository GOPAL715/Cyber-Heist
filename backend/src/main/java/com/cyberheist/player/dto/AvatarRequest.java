package com.cyberheist.player.dto;

import jakarta.validation.constraints.NotBlank;

/** Choosing an avatar by emoji. Membership in the allowed set is enforced server-side. */
public record AvatarRequest(
        @NotBlank(message = "Avatar is required") String emoji
) {
}
