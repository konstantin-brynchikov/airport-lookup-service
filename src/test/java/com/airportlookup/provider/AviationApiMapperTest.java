package com.airportlookup.provider;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.provider.aviationapi.AviationApiAirportDto;
import com.airportlookup.provider.aviationapi.AviationApiMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AviationApiMapperTest {

    @Test
    void mapsAllFieldsCorrectly() {
        var dto = new AviationApiAirportDto(
                "AIRPORT",       // type
                "KJFK",          // icaoIdent
                "JFK",           // faaIdent
                "JOHN F KENNEDY INTL", // facilityName
                "13",            // elevation
                "NEW YORK",      // city
                "New York",      // region
                "QUEENS",        // county
                "NY",            // state
                "40.6399",       // latitudeSec
                "-73.7787",      // longitudeSec
                "02/15/2026"     // effectiveDate
        );

        AirportDetails result = AviationApiMapper.toDomain(dto, "aviationapi.com");

        assertThat(result.icao()).isEqualTo("KJFK");
        assertThat(result.faa()).isEqualTo("JFK");
        assertThat(result.name()).isEqualTo("JOHN F KENNEDY INTL");
        assertThat(result.location().city()).isEqualTo("NEW YORK");
        assertThat(result.location().region()).isEqualTo("New York");
        assertThat(result.location().county()).isEqualTo("QUEENS");
        assertThat(result.location().state()).isEqualTo("NY");
        assertThat(result.location().latitude()).isEqualTo("40.6399");
        assertThat(result.location().longitude()).isEqualTo("-73.7787");
        assertThat(result.elevationFt()).isEqualTo(13);
        assertThat(result.source().provider()).isEqualTo("aviationapi.com");
        assertThat(result.source().retrievedAt()).isNotNull();
        assertThat(result.source().effectiveAt()).isNotNull();
    }

    @Test
    void handlesNullAndBlankFields() {
        var dto = new AviationApiAirportDto(
                null,            // type
                null,            // icaoIdent
                "  ",            // faaIdent
                "",              // facilityName
                "not-a-number",  // elevation
                null,            // city
                null,            // region
                null,            // county
                null,            // state
                null,            // latitudeSec
                null,            // longitudeSec
                null             // effectiveDate
        );

        AirportDetails result = AviationApiMapper.toDomain(dto, "test-provider");

        assertThat(result.icao()).isNull();
        assertThat(result.faa()).isNull();
        assertThat(result.name()).isNull();
        assertThat(result.location().city()).isNull();
        assertThat(result.location().latitude()).isNull();
        assertThat(result.location().longitude()).isNull();
        assertThat(result.elevationFt()).isNull();
        assertThat(result.source().provider()).isEqualTo("test-provider");
    }

    @Test
    void handlesElevationWithDecimal() {
        var dto = new AviationApiAirportDto(
                null,            // type
                "KTEST",         // icaoIdent
                null,            // faaIdent
                "Test Airport",  // facilityName
                "622.5",         // elevation
                "City",          // city
                null,            // region
                null,            // county
                null,            // state
                "55.9726",       // latitudeSec
                "37.4146",       // longitudeSec
                null             // effectiveDate
        );

        AirportDetails result = AviationApiMapper.toDomain(dto, "test");
        assertThat(result.elevationFt()).isEqualTo(622);
        assertThat(result.location().latitude()).isEqualTo("55.9726");
    }
}
