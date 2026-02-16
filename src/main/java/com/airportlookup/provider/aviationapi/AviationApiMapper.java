package com.airportlookup.provider.aviationapi;

import com.airportlookup.domain.AirportDetails;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Maps aviationapi.com DTOs to the canonical domain model.
 * Handles null/missing fields defensively.
 */
public final class AviationApiMapper {

    private AviationApiMapper() {}

    public static AirportDetails toDomain(AviationApiAirportDto dto, String providerName) {
        return new AirportDetails(
                nullIfBlank(dto.icaoIdent()),
                nullIfBlank(dto.faaIdent()),
                nullIfBlank(dto.facilityName()),
                new AirportDetails.Location(
                        nullIfBlank(dto.city()),
                        nullIfBlank(dto.region()),
                        nullIfBlank(dto.county()),
                        nullIfBlank(dto.state()),
                        nullIfBlank(dto.latitudeSec()),
                        nullIfBlank(dto.longitudeSec())
                ),
                parseIntOrNull(dto.elevation()),
                new AirportDetails.Source(
                        providerName,
                        Instant.now(),
                        parseDateOrNull(dto.effectiveDate())
                )
        );
    }

    private static String nullIfBlank(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }

    private static Integer parseIntOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return (int) Double.parseDouble(value.strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static final DateTimeFormatter EFFECTIVE_DATE_FORMAT =
            DateTimeFormatter.ofPattern("MM/dd/yyyy");

    private static Instant parseDateOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value.strip(), EFFECTIVE_DATE_FORMAT)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
