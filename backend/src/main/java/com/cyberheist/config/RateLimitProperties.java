package com.cyberheist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

/**
 * Rate limiting for the authentication endpoints.
 *
 * <p>Counters live in the store selected by {@code store}: in memory by
 * default (single instance, no infrastructure), or in Redis when the backend
 * runs horizontally so every instance enforces the same limit.
 *
 * @param store          where the fixed-window counters are kept
 * @param trustedProxies the reverse proxies whose {@code X-Forwarded-For} header
 *                       may be believed. Empty by default: this deployment has no
 *                       proxy, so the peer address is the client's address. An
 *                       operator who puts one in front names it here, by address
 *                       or by CIDR block. A header from any other peer is
 *                       ignored, so a direct client cannot choose its own limit
 *                       key.
 */
@ConfigurationProperties(prefix = "app.security.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int maxAttempts,
        Duration window,
        List<String> trustedProxies,
        RateLimitStoreType store
) {
    public RateLimitProperties {
        if (maxAttempts <= 0) {
            maxAttempts = 20;
        }
        window = window == null || window.isNegative() || window.isZero() ? Duration.ofMinutes(1) : window;
        trustedProxies = trustedProxies == null ? List.of() : List.copyOf(trustedProxies);
        store = store == null ? RateLimitStoreType.MEMORY : store;
    }
}