package com.cyberheist.security;

import com.cyberheist.config.CookieProperties;
import com.cyberheist.config.JwtProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * The one place that knows how the refresh token travels: an {@code HttpOnly}
 * cookie, never a response body field and never JavaScript-readable storage.
 *
 * <p>{@code HttpOnly} is the point — a cross-site scripting flaw in the SPA
 * can read an access token from memory, but it cannot read, exfiltrate or
 * replay this cookie; it can only let the browser present it to the refresh
 * endpoint. The default {@code SameSite=Lax} additionally withholds it from
 * cross-site POSTs, which covers the cookie-authenticated refresh/logout
 * endpoints against CSRF while still sending it on same-site requests
 * (including the host-dev setup, where the SPA and API are same-site on
 * different ports). Split-domain deployments configure {@code None} (with
 * {@code Secure}) instead - see {@link CookieProperties} - trading that
 * CSRF withholding for the cookie being sent cross-site at all.
 *
 * <p>The path is scoped to the auth endpoints that present it, and the
 * max-age matches the server-side refresh-token lifetime, so the browser
 * discards it exactly when the stored token expires anyway.
 */
@Component
public class RefreshTokenCookie {

    public static final String NAME = "refresh_token";
    public static final String PATH = "/api/v1/auth";

    private final CookieProperties cookieProperties;
    private final Duration maxAge;

    public RefreshTokenCookie(CookieProperties cookieProperties, JwtProperties jwtProperties) {
        this.cookieProperties = cookieProperties;
        this.maxAge = Duration.ofSeconds(jwtProperties.refreshTokenExpiresInSeconds());
    }

    /** The cookie carrying a freshly issued (or rotated) refresh token. */
    public ResponseCookie issue(String rawRefreshToken) {
        return base(rawRefreshToken).maxAge(maxAge).build();
    }

    /** An expired cookie with the same name/path/scope, clearing the browser's copy. */
    public ResponseCookie clear() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(cookieProperties.secure())
                .sameSite(cookieProperties.sameSite())
                .path(PATH);
    }
}
