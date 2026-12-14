package com.cyberheist.player.dto;

/**
 * One mobile push-token registration (Phase 128).
 *
 * @param token    the platform push token for this device/install
 * @param platform ANDROID or IOS (anything else is stored as ANDROID)
 */
public record DeviceRegistrationRequest(
        String token,
        String platform
) {
}
