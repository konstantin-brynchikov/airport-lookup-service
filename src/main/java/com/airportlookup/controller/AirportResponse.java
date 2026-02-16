package com.airportlookup.controller;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * API response DTO for airport details.
 * Stable contract — nullable fields allowed; structure must not change.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
@Schema(description = "Airport details response")
public record AirportResponse(
        @Schema(description = "ICAO airport code", example = "KJFK")
        String icao,

        @Schema(description = "FAA airport code (nullable)", example = "JFK", nullable = true)
        String faa,

        @Schema(description = "Airport name", example = "John F Kennedy International")
        String name,

        @Schema(description = "Airport location")
        LocationDto location,

        @Schema(description = "Elevation in feet (nullable)", example = "13", nullable = true)
        Integer elevationFt,

        @Schema(description = "Data source metadata")
        SourceDto source
) {
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record LocationDto(
            @Schema(example = "New York") String city,
            @Schema(example = "AEA", nullable = true) String region,
            @Schema(example = "QUEENS", nullable = true) String county,
            @Schema(example = "NY", nullable = true) String state,
            @Schema(example = "40.6399N", nullable = true) String latitude,
            @Schema(example = "73.7787W", nullable = true) String longitude
    ) {}

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record SourceDto(
            @Schema(example = "aviationapi.com") String provider,
            @Schema(example = "2026-02-15T10:00:00Z") String retrievedAt,
            @Schema(example = "2026-02-15T10:00:00Z") String effectiveAt
    ) {}
}
