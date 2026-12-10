package com.cyberheist.config;

import com.cyberheist.security.InMemoryRateLimitStore;
import com.cyberheist.security.RateLimitStore;
import com.cyberheist.security.RedisRateLimitStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Clock;

/**
 * Selects the rate-limit counter store from configuration.
 *
 * <p>{@code memory} (the default) needs no infrastructure. {@code redis}
 * shares counters across instances and fails fast at startup if no
 * {@link StringRedisTemplate} is available, rather than silently limiting
 * per-instance while the operator believes otherwise.
 */
@Configuration
public class RateLimitConfig {

    @Bean
    RateLimitStore rateLimitStore(RateLimitProperties properties,
                                  ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        if (properties.store() == RateLimitStoreType.REDIS) {
            StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
            if (redisTemplate == null) {
                throw new IllegalStateException(
                        "app.security.rate-limit.store=redis requires spring-boot-starter-data-redis "
                                + "and spring.data.redis.* configuration");
            }
            return new RedisRateLimitStore(redisTemplate,
                    new InMemoryRateLimitStore(Clock.systemUTC()));
        }
        return new InMemoryRateLimitStore(Clock.systemUTC());
    }
}
