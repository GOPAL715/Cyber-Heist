package com.cyberheist.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Per-instance fixed-window counters held in a {@link ConcurrentHashMap}.
 *
 * <p>This is the right store for a single backend instance (local
 * development, the test suite) and the fallback the Redis store degrades to
 * when Redis is unreachable. It is <em>not</em> shared between instances:
 * behind a load balancer each instance would keep its own counters, so the
 * effective limit becomes {@code maxAttempts} times the instance count.
 */
public final class InMemoryRateLimitStore implements RateLimitStore {

    /** One client's counter plus the instant its current window opened. */
    private record Window(Instant startedAt, AtomicInteger attempts) {
        boolean isExpired(Instant now, Duration window) {
            return Duration.between(startedAt, now).compareTo(window) >= 0;
        }
    }

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public InMemoryRateLimitStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void recordFailure(String clientKey, Duration window) {
        windows.compute(clientKey, (key, existing) -> {
            Instant now = clock.instant();
            if (existing == null || existing.isExpired(now, window)) {
                return new Window(now, new AtomicInteger(1));
            }
            existing.attempts().incrementAndGet();
            return existing;
        });
    }

    @Override
    public boolean isBlocked(String clientKey, Duration window, int maxAttempts) {
        Window current = windows.get(clientKey);
        if (current == null) {
            return false;
        }
        if (current.isExpired(clock.instant(), window)) {
            windows.remove(clientKey, current);
            return false;
        }
        return current.attempts().get() >= maxAttempts;
    }

    @Override
    public void recordSuccess(String clientKey) {
        windows.remove(clientKey);
    }
}
