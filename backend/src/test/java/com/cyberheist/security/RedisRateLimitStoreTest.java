package com.cyberheist.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the Redis-backed store, with the template mocked out. */
class RedisRateLimitStoreTest {

    private static final String CLIENT = "203.0.113.7";
    private static final String KEY = "cyberheist:auth-rate-limit:" + CLIENT;
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private StringRedisTemplate redis;
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
    private RedisRateLimitStore store;

    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        when(redis.opsForValue()).thenReturn(valueOperations);
        store = new RedisRateLimitStore(redis,
                new InMemoryRateLimitStore(Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)));
    }

    @Test
    @DisplayName("records a failure with the atomic increment script and window TTL")
    void recordFailureExecutesScript() {
        when(redis.execute(any(RedisScript.class), eq(List.of(KEY)), eq("60000"))).thenReturn(1L);

        store.recordFailure(CLIENT, WINDOW);

        verify(redis).execute(any(RedisScript.class), eq(List.of(KEY)), eq("60000"));
    }

    @Test
    @DisplayName("blocks only when the shared counter reaches the limit")
    void isBlockedAtLimit() {
        when(valueOperations.get(KEY)).thenReturn("19");
        assertThat(store.isBlocked(CLIENT, WINDOW, 20)).isFalse();

        when(valueOperations.get(KEY)).thenReturn("20");
        assertThat(store.isBlocked(CLIENT, WINDOW, 20)).isTrue();
    }

    @Test
    @DisplayName("is not blocked when the client has no counter yet")
    void isNotBlockedWithoutCounter() {
        when(valueOperations.get(KEY)).thenReturn(null);

        assertThat(store.isBlocked(CLIENT, WINDOW, 20)).isFalse();
    }

    @Test
    @DisplayName("success deletes the shared counter")
    void recordSuccessDeletesKey() {
        store.recordSuccess(CLIENT);

        verify(redis).delete(KEY);
    }

    @Test
    @DisplayName("falls back to in-memory counting while Redis is unreachable")
    void fallsBackWhenRedisIsDown() {
        when(redis.execute(any(RedisScript.class), any(), any()))
                .thenThrow(new RedisConnectionFailureException("down"));
        when(valueOperations.get(any())).thenThrow(new RedisConnectionFailureException("down"));
        when(redis.delete(anyString())).thenThrow(new RedisConnectionFailureException("down"));

        store.recordFailure(CLIENT, WINDOW);
        store.recordFailure(CLIENT, WINDOW);

        // The in-memory fallback counted both failures for this instance.
        assertThat(store.isBlocked(CLIENT, WINDOW, 2)).isTrue();

        // And a success clears the fallback too, without throwing.
        store.recordSuccess(CLIENT);
        assertThat(store.isBlocked(CLIENT, WINDOW, 2)).isFalse();
    }
}
