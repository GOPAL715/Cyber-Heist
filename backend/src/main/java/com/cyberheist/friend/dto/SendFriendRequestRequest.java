package com.cyberheist.friend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Asking another player to be friends, addressed by their public username.
 *
 * <p>The username is the only field: there is no user-id parameter to aim
 * at arbitrary accounts, and no message body — the request either exists or
 * it does not.
 */
public record SendFriendRequestRequest(
        @NotBlank(message = "Username is required")
        @Size(max = 32, message = "Username must be at most 32 characters")
        String username
) {
}
