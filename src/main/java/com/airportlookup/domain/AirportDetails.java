package com.airportlookup.domain;

import java.time.Instant;

/**
 * Canonical domain model for airport information.
 * Provider-agnostic; all provider DTOs map into this.
 */
public record AirportDetails(
        String icao,
        String faa,
        String name,
        Location location,
        Integer elevationFt,
        Source source
) {

    public record Location(
            String city,
            String region,
            String county,
            String state,
            String latitude,
            String longitude
    ) {}

    public record Source(
            String provider,
            Instant retrievedAt,
            Instant effectiveAt
    ) {}
}
