package com.cyberheist.auth;

import com.cyberheist.auth.dto.AuthResponse;
import com.cyberheist.auth.dto.LoginRequest;
import com.cyberheist.auth.dto.RegisterRequest;
import com.cyberheist.auth.dto.UserResponse;
import com.cyberheist.common.ApiResponse;
import com.cyberheist.security.AuthRateLimitFilter;
import com.cyberheist.security.RefreshTokenCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Authentication endpoints.
 *
 * <p>Controllers stay thin: validation happens through the DTO constraints and
 * all logic lives in the services.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegistrationService registrationService;
    private final AuthService authService;
    private final AuthRateLimitFilter rateLimitFilter;
    private final RefreshTokenCookie refreshTokenCookie;

    public AuthController(RegistrationService registrationService,
                          AuthService authService,
                          AuthRateLimitFilter rateLimitFilter,
                          RefreshTokenCookie refreshTokenCookie) {
        this.registrationService = registrationService;
        this.authService = authService;
        this.rateLimitFilter = rateLimitFilter;
        this.refreshTokenCookie = refreshTokenCookie;
    }

    /**
     * Registers a new player and returns the created account.
     *
     * <p>Failed registrations count towards the same per-client rate limit as
     * failed logins: enumeration probes (duplicate username, duplicate email)
     * would otherwise be free to run unbounded. A success deliberately does not
     * clear the window, because a successful signup says nothing about the
     * client's prior probing.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest request,
                                                             HttpServletRequest httpRequest) {
        UserResponse created;
        try {
            created = registrationService.register(request);
        } catch (RuntimeException ex) {
            rateLimitFilter.recordFailure(rateLimitFilter.clientKey(httpRequest));
            throw ex;
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.of(created, "Account created successfully"));
    }

    /**
     * Exchanges credentials for an access token in the body and the refresh
     * token in an {@code HttpOnly} cookie. The refresh token never appears in
     * a body, so no script can read it.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request,
                                                          HttpServletRequest httpRequest) {
        AuthService.IssuedSession issued;
        try {
            issued = authService.login(request);
        } catch (RuntimeException ex) {
            // Only failed attempts count towards the rate limit.
            rateLimitFilter.recordFailure(rateLimitFilter.clientKey(httpRequest));
            throw ex;
        }
        rateLimitFilter.recordSuccess(rateLimitFilter.clientKey(httpRequest));
        return withRefreshCookie(issued, "Login successful");
    }

    /**
     * Rotates the refresh token presented in the cookie and issues a new
     * access token (body) with the rotated cookie.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @CookieValue(value = RefreshTokenCookie.NAME, required = false) String refreshToken) {
        return withRefreshCookie(authService.refresh(refreshToken), "Token refreshed");
    }

    /**
     * Revokes the supplied refresh token.
     *
     * <p>Public by design: a client whose access token has already expired must
     * still be able to end its session. The refresh token itself is the
     * credential being presented, so it is always verified.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> logout(
            @CookieValue(value = RefreshTokenCookie.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        ResponseCookie cleared = refreshTokenCookie.clear();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .body(ApiResponse.of(Map.of("revoked", true), "Logged out successfully"));
    }

    /** Attaches the rotated refresh cookie to an issued-session response. */
    private ResponseEntity<ApiResponse<AuthResponse>> withRefreshCookie(AuthService.IssuedSession issued, String message) {
        ResponseCookie cookie = refreshTokenCookie.issue(issued.rawRefreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of(issued.response(), message));
    }
}