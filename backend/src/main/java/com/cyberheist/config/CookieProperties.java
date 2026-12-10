package com.cyberheist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Flags for the refresh-token cookie.
 *
 * @param secure marks the cookie {@code Secure} (HTTPS only). Off by default
 *               so plain-HTTP local development works; production
 *               deployments behind HTTPS must set it to {@code true}.
 * @param sameSite the {@code SameSite} attribute. {@code Lax} (the default)
 *                 covers same-origin deployments and host-dev (different
 *                 ports, still same-site). Split-domain deployments - SPA
 *                 and API on different registrable domains, e.g. Vercel +
 *                 Render - must set {@code None} so the browser will send
 *                 the cookie on cross-site refresh calls, which in turn
 *                 requires {@code secure=true} (browsers reject
 *                 {@code SameSite=None} without {@code Secure}).
 */
@ConfigurationProperties(prefix = "app.security.cookie")
public record CookieProperties(boolean secure, String sameSite) {

    public CookieProperties {
        sameSite = sameSite == null || sameSite.isBlank() ? "Lax" : sameSite.trim();
        if ("None".equalsIgnoreCase(sameSite) && !secure) {
            throw new IllegalArgumentException(
                    "SameSite=None requires the Secure flag (COOKIE_SECURE=true)");
        }
    }
}
