package com.cyberheist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Flags for the refresh-token cookie.
 *
 * @param secure marks the cookie {@code Secure} (HTTPS only). Off by default
 *               so plain-HTTP local development works; production
 *               deployments behind HTTPS must set it to {@code true}.
 */
@ConfigurationProperties(prefix = "app.security.cookie")
public record CookieProperties(boolean secure) {
}
