package com.cyberheist.config;

/**
 * Where the authentication rate limiter keeps its counters.
 *
 * <p>{@link #MEMORY} is per-instance and needs no infrastructure — right for
 * local development and tests. {@link #REDIS} shares the counters across
 * every backend instance, which is required once the API is scaled
 * horizontally behind a load balancer.
 */
public enum RateLimitStoreType {
    MEMORY,
    REDIS
}
