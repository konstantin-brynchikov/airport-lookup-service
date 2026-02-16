package com.airportlookup.service;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.error.*;
import com.airportlookup.observability.LookupMetrics;
import com.github.benmanes.caffeine.cache.Cache;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * Application service for airport lookups.
 * Validates input, manages caching, and delegates to the resilient provider.
 */
@Service
public class AirportLookupService {
    private static final Logger log = LoggerFactory.getLogger(AirportLookupService.class);
    private static final Pattern ICAO_PATTERN = Pattern.compile("^[A-Z0-9]{4}$");

    private final ResilientAirportDataProvider resilientProvider;
    private final LookupMetrics metrics;
    private final @Nullable Cache<String, AirportDetails> cache;

    public AirportLookupService(ResilientAirportDataProvider resilientProvider,
                                LookupMetrics metrics,
                                @Nullable Cache<String, AirportDetails> cache) {
        this.resilientProvider = resilientProvider;
        this.metrics = metrics;
        this.cache = cache;
    }

    /**
     * Look up airport by ICAO code. Validates, checks cache, calls provider with resilience.
     */
    public AirportDetails lookup(String rawIcao) {
        String icao = normalizeAndValidate(rawIcao);

        // Check cache first
        if (cache != null) {
            AirportDetails cached = cache.getIfPresent(icao);
            if (cached != null) {
                log.debug("Cache hit for ICAO: {}", icao);
                metrics.recordRequest("cache_hit");
                return cached;
            }
        }

        try {
            AirportDetails result = resilientProvider.fetchByIcao(icao);

            if (cache != null && result != null) {
                cache.put(icao, result);
            }

            metrics.recordRequest("success");
            return result;

        } catch (AirportLookupException e) {
            // On upstream failure, try serving stale cache entry if available
            if (cache != null && isUpstreamFailure(e)) {
                AirportDetails stale = cache.getIfPresent(icao);
                if (stale != null) {
                    log.warn("Serving stale cache entry for {} due to upstream failure: {}", icao, e.getMessage());
                    metrics.recordRequest("cache_stale");
                    return stale;
                }
            }
            metrics.recordRequest(e.getErrorCode().toLowerCase());
            throw e;
        } catch (CallNotPermittedException e) {
            // Circuit breaker open — try stale cache
            if (cache != null) {
                AirportDetails stale = cache.getIfPresent(icao);
                if (stale != null) {
                    log.warn("Serving stale cache for {} — circuit breaker open", icao);
                    metrics.recordRequest("cache_stale");
                    return stale;
                }
            }
            metrics.recordRequest("circuit_open");
            throw new UpstreamUnavailableException(e);
        }
    }

    private String normalizeAndValidate(String rawIcao) {
        if (rawIcao == null) {
            throw new InvalidIcaoException("");
        }
        String icao = rawIcao.trim().toUpperCase();
        if (!ICAO_PATTERN.matcher(icao).matches()) {
            throw new InvalidIcaoException(rawIcao);
        }
        return icao;
    }

    private boolean isUpstreamFailure(AirportLookupException e) {
        return e instanceof UpstreamTimeoutException
                || e instanceof UpstreamServerException
                || e instanceof UpstreamUnavailableException;
    }
}
