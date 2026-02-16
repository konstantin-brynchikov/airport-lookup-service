package com.airportlookup.service;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.provider.AirportDataProvider;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

/**
 * Decorates an {@link AirportDataProvider} with resilience4j annotations
 * (circuit breaker, retry, rate limiter).
 *
 * <p>Extracted as a separate bean so that Spring AOP proxies can intercept
 * the annotated method — calling a resilience-annotated method on {@code this}
 * bypasses the proxy and the annotations have no effect.</p>
 */
@Component
public class ResilientAirportDataProvider {

    private final AirportDataProvider provider;

    public ResilientAirportDataProvider(AirportDataProvider provider) {
        this.provider = provider;
    }

    @CircuitBreaker(name = "aviationApi")
    @Retry(name = "aviationApi")
    @RateLimiter(name = "aviationApi")
    public AirportDetails fetchByIcao(String icao) {
        return provider.fetchByIcao(icao);
    }
}
