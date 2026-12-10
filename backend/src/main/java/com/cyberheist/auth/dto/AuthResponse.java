package com.cyberheist.auth.dto;

import java.util.UUID;

/**
 * Access token plus the authenticated account, returned by login and refresh.
 *
 * <p>The refresh token is deliberately <em>absent</em>: it travels only as an
 * {@code HttpOnly} cookie (see {@code RefreshTokenCookie}), so no script in
 * the browser can read it. {@code refreshExpiresIn} still reports its
 * lifetime for display purposes.
 *
 * @param accessToken       short lived JWT, sent as {@code Authorization: Bearer ...}
 * @param tokenType         always {@code Bearer}
 * @param expiresIn         access token lifetime in seconds
 * @param refreshExpiresIn  refresh token lifetime in seconds
 * @param user              safe account information
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        long refreshExpiresIn,
        UserResponse user
) {
    public static final String BEARER = "Bearer";

    public static AuthResponse of(String accessToken,
                                  long expiresIn,
                                  long refreshExpiresIn,
                                  UserResponse user) {
        return new AuthResponse(accessToken, BEARER, expiresIn, refreshExpiresIn, user);
    }
}