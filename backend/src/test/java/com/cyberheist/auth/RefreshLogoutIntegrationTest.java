package com.cyberheist.auth;

import com.cyberheist.IntegrationTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Refresh token rotation and logout revocation, exercised the way a browser
 * presents them: the token only ever travels in the {@code refresh_token}
 * cookie, never in a request or response body.
 */
class RefreshLogoutIntegrationTest extends IntegrationTestSupport {

    private static final String COOKIE = "refresh_token";

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RefreshTokenGenerator refreshTokenGenerator;

    /** Logs in and returns the refresh cookie value from the response. */
    private String loginCookie(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", email, "password", VALID_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie(COOKIE);
        assertThat(cookie).isNotNull();
        return cookie.getValue();
    }

    /** Performs a refresh presenting the given cookie value. */
    private MvcResult refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie(COOKIE, refreshToken)))
                .andReturn();
    }

    @Test
    @DisplayName("login sets a hardened HttpOnly refresh cookie and no refresh token in the body")
    void loginSetsHttpOnlyCookie() throws Exception {
        registerPlayer("cookier", "cookie@example.com");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", "cookie@example.com", "password", VALID_PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(cookie().exists(COOKIE))
                .andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().path(COOKIE, "/api/v1/auth"))
                .andExpect(cookie().value(COOKIE, org.hamcrest.Matchers.not(org.hamcrest.Matchers.emptyString())));
    }

    @Test
    @DisplayName("exchanges a refresh cookie for a new access token")
    void refreshIssuesNewAccessToken() throws Exception {
        registerPlayer("refresher", "refresh@example.com");

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(COOKIE, loginCookie("refresh@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.data.user.username").value("refresher"))
                .andExpect(cookie().exists(COOKIE));
    }

    @Test
    @DisplayName("rotates the refresh token: the old one cannot be reused")
    void refreshRotatesToken() throws Exception {
        registerPlayer("rotator", "rotate@example.com");
        String original = loginCookie("rotate@example.com");

        MvcResult rotatedResult = refresh(original);
        String rotated = rotatedResult.getResponse().getCookie(COOKIE).getValue();
        assertThat(rotated).isNotEqualTo(original);

        // Replaying the consumed token must now fail.
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie(COOKIE, original)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("stores only the hash of the refresh token, never the raw value")
    void storesOnlyTheHash() throws Exception {
        registerPlayer("hashstore", "hashstore@example.com");
        String rawToken = loginCookie("hashstore@example.com");

        assertThat(refreshTokenRepository.findByTokenHash(rawToken)).isEmpty();
        assertThat(refreshTokenRepository.findAll())
                .isNotEmpty()
                .allSatisfy(stored -> assertThat(stored.getTokenHash())
                        .isNotEqualTo(rawToken)
                        .hasSize(64));
    }

    @Test
    @DisplayName("logout revokes the refresh token so it cannot be used again")
    void logoutRevokesToken() throws Exception {
        registerPlayer("logouter", "logout@example.com");
        String refreshToken = loginCookie("logout@example.com");

        MvcResult result = mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new Cookie(COOKIE, refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        // The browser's copy is cleared with an expired cookie of the same name/path.
        Cookie cleared = result.getResponse().getCookie(COOKIE);
        assertThat(cleared).isNotNull();
        assertThat(cleared.getValue()).isEmpty();
        assertThat(cleared.getMaxAge()).isEqualTo(0);

        // Revoked server side...looked up by hash, because the raw token is not stored.
        String tokenHash = refreshTokenGenerator.hash(refreshToken);
        assertThat(refreshTokenRepository.findByTokenHash(tokenHash))
                .hasValueSatisfying(token -> assertThat(token.isRevoked()).isTrue());

        // ...and therefore useless.
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie(COOKIE, refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("logout is idempotent and never discloses whether the token existed")
    void logoutIsIdempotent() throws Exception {
        registerPlayer("idempotent", "idempotent@example.com");
        String refreshToken = loginCookie("idempotent@example.com");

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie(COOKIE, refreshToken)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Logged out successfully"));
        }

        // No cookie at all is also a successful no-op.
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }

    @Test
    @DisplayName("rejects an unknown refresh token with 401")
    void rejectsUnknownRefreshToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(COOKIE, "not-a-real-token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("rejects a refresh request presenting no cookie with 401")
    void rejectsMissingRefreshCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }
}
