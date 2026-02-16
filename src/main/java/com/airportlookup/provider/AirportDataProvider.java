package com.airportlookup.provider;

import com.airportlookup.domain.AirportDetails;

/**
 * Abstraction for airport data providers.
 * Implement this interface to add new data sources.
 */
public interface AirportDataProvider {

    /**
     * Fetch airport details by ICAO code.
     *
     * @param icao validated 4-character ICAO code (uppercase)
     * @return airport details from the provider
     * @throws com.airportlookup.error.AirportNotFoundException if ICAO not found
     * @throws com.airportlookup.error.UpstreamTimeoutException on timeout
     * @throws com.airportlookup.error.UpstreamRateLimitedException on 429
     * @throws com.airportlookup.error.UpstreamServerException on 5xx
     */
    AirportDetails fetchByIcao(String icao);

    /**
     * @return human-readable provider name for source attribution
     */
    String providerName();
}
