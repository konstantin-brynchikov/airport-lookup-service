package com.airportlookup.config;

import com.airportlookup.domain.AirportDetails;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Optional in-memory Caffeine cache for airport details.
 * Bounded by max-size and TTL. Enabled via app.cache.enabled=true.
 */
@Configuration
@ConditionalOnProperty(name = "app.cache.enabled", havingValue = "true", matchIfMissing = true)
public class CacheConfig {

    @Value("${app.cache.ttl-seconds}")
    private int ttlSeconds;

    @Value("${app.cache.max-size}")
    private int maxSize;

    @Bean
    public Cache<String, AirportDetails> airportCache() {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterWrite(Duration.ofSeconds(ttlSeconds))
                .recordStats()
                .build();
    }
}
