package com.cyberheist.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cyberheist.config.CookieProperties;
import com.cyberheist.config.JwtProperties;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The refresh cookie's wire attributes, driven by {@link CookieProperties}:
 * Lax by default for same-origin deploys, and None only together with
 * Secure (split-domain deploys must satisfy both or not boot).
 */
class RefreshTokenCookieTest {

    private static final JwtProperties JWT = new JwtProperties(
            "test-secret-at-least-32-bytes-long!!", "cyber-heist-test",
            Duration.ofMinutes(15), Duration.ofDays(7));

    @Test
    @DisplayName("defaults to SameSite=Lax without Secure for local development")
    void laxByDefault() {
        var properties = new CookieProperties(false, null);
        assertThat(properties.sameSite()).isEqualTo("Lax");

        String header = new RefreshTokenCookie(properties, JWT).issue("raw-token").toString();
        assertThat(header).contains("SameSite=Lax");
        assertThat(header).doesNotContain("Secure");
        assertThat(header).contains("HttpOnly");
        assertThat(header).contains("Path=/api/v1/auth");
    }

    @Test
    @DisplayName("split-domain settings emit SameSite=None with Secure")
    void noneWithSecure() {
        var properties = new CookieProperties(true, "None");
        String header = new RefreshTokenCookie(properties, JWT).issue("raw-token").toString();
        assertThat(header).contains("SameSite=None");
        assertThat(header).contains("Secure");
    }

    @Test
    @DisplayName("SameSite=None without Secure is refused at configuration time")
    void noneWithoutSecureRejected() {
        assertThatThrownBy(() -> new CookieProperties(false, "None"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SameSite=None requires");
    }
}
