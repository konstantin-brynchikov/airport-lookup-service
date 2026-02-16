package com.airportlookup.controller;

import com.airportlookup.domain.AirportDetails;

import java.time.format.DateTimeFormatter;

/**
 * Maps domain model to API response DTO.
 */
public final class AirportResponseMapper {

    private AirportResponseMapper() {}

    public static AirportResponse toResponse(AirportDetails details) {
        return new AirportResponse(
                details.icao(),
                details.faa(),
                details.name(),
                new AirportResponse.LocationDto(
                        details.location().city(),
                        details.location().region(),
                        details.location().county(),
                        details.location().state(),
                        details.location().latitude(),
                        details.location().longitude()
                ),
                details.elevationFt(),
                new AirportResponse.SourceDto(
                        details.source().provider(),
                        details.source().retrievedAt() != null
                                ? DateTimeFormatter.ISO_INSTANT.format(details.source().retrievedAt())
                                : null,
                        details.source().effectiveAt() != null
                                ? DateTimeFormatter.ISO_INSTANT.format(details.source().effectiveAt())
                                : null
                )
        );
    }
}
