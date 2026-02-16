package com.airportlookup.provider.aviationapi;

import com.airportlookup.domain.AirportDetails;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO representing the raw airport object from aviationapi.com.
 * Kept separate from domain model to isolate upstream schema changes.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AviationApiAirportDto(
        @JsonProperty("type") String type,
        @JsonProperty("icao_ident") String icaoIdent,
        @JsonProperty("faa_ident") String faaIdent,
        @JsonProperty("facility_name") String facilityName,
        @JsonProperty("elevation") String elevation,

        @JsonProperty("city") String city,
        @JsonProperty("region") String region,
        @JsonProperty("county") String county,
        @JsonProperty("state") String state,
        @JsonProperty("latitude_sec") String latitudeSec,
        @JsonProperty("longitude_sec") String longitudeSec,
        @JsonProperty("effective_date") String effectiveDate
) {}

