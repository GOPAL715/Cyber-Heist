package com.cyberheist.security;

import java.time.Duration;

/**
 * Storage for the authentication rate limiter's fixed-window counters.
 *
 * <p>The semantics are identical whichever store is plugged in: the window
 * opens at the first failed attempt, failures are counted until the window
 * elapses, and a successful login clears the client's history. Only the
 * <em>scope</em> differs — memory is per-instance, Redis is shared by every
 * instance behind a load balancer.
 */
public interface RateLimitStore {

    /** Records one failed attempt for this client, opening a window if needed. */
    void recordFailure(String clientKey, Duration window);

    /** Whether this client has already exhausted its attempts in the window. */
    boolean isBlocked(String clientKey, Duration window, int maxAttempts);

    /** Clears the failure history, called after a successful login. */
    void recordSuccess(String clientKey);
}
