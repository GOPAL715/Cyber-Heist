package com.cyberheist.player.dto;

/** Password re-authentication for permanent account deletion (Phase 129). */
public record DeleteAccountRequest(
        String password
) {
}
