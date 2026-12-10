package com.cyberheist.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.List;

/**
 * Shared fixed-window counters in Redis, so every backend instance enforces
 * one limit per client instead of one limit per instance.
 *
 * <p>Recording a failure is a single atomic Lua script (increment, and set
 * the expiry only when the window opens), so concurrent instances cannot
 * race each other into a counter without a TTL or a lost first increment.
 * The window therefore opens at the first failure and every later failure in
 * the same window shares that deadline — the same semantics as
 * {@link InMemoryRateLimitStore}.
 *
 * <p>If Redis is unreachable the store degrades to the supplied in-memory
 * fallback (per-instance counting) and logs a warning, rather than failing
 * login requests outright or silently disabling the limiter. Availability of
 * authentication must not depend on Redis being up; the limit merely becomes
 * per-instance until Redis returns.
 */
public final class RedisRateLimitStore implements RateLimitStore {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimitStore.class);

    private static final String KEY_PREFIX = "cyberheist:auth-rate-limit:";

    /** INCR the counter; open the window (PEXPIRE) only on the first failure. */
    private static final DefaultRedisScript<Long> INCREMENT_SCRIPT = new DefaultRedisScript<>("""
            local count = redis.call('INCR', KEYS[1])
            if count == 1 then
              redis.call('PEXPIRE', KEYS[1], ARGV[1])
            end
            return count
            """, Long.class);

    private final StringRedisTemplate redis;
    private final InMemoryRateLimitStore fallback;

    public RedisRateLimitStore(StringRedisTemplate redis, InMemoryRateLimitStore fallback) {
        this.redis = redis;
        this.fallback = fallback;
    }

    @Override
    public void recordFailure(String clientKey, Duration window) {
        try {
            redis.execute(INCREMENT_SCRIPT, List.of(key(clientKey)), String.valueOf(window.toMillis()));
        } catch (RuntimeException ex) {
            log.warn("Redis rate-limit store unavailable; counting {} in memory this instance: {}",
                    clientKey, ex.toString());
            fallback.recordFailure(clientKey, window);
        }
    }

    @Override
    public boolean isBlocked(String clientKey, Duration window, int maxAttempts) {
        try {
            String value = redis.opsForValue().get(key(clientKey));
            return value != null && Long.parseLong(value) >= maxAttempts;
        } catch (RuntimeException ex) {
            log.warn("Redis rate-limit store unavailable; checking {} against in-memory counts: {}",
                    clientKey, ex.toString());
            return fallback.isBlocked(clientKey, window, maxAttempts);
        }
    }

    @Override
    public void recordSuccess(String clientKey) {
        try {
            redis.delete(key(clientKey));
        } catch (RuntimeException ex) {
            log.warn("Redis rate-limit store unavailable; clearing {} from in-memory counts: {}",
                    clientKey, ex.toString());
        }
        fallback.recordSuccess(clientKey);
    }

    private static String key(String clientKey) {
        return KEY_PREFIX + clientKey;
    }
}
