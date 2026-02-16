package com.airportlookup.service;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.error.InvalidIcaoException;
import com.airportlookup.observability.LookupMetrics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AirportLookupServiceTest {

    private ResilientAirportDataProvider mockResilientProvider;
    private LookupMetrics mockMetrics;
    private AirportLookupService service;

    @BeforeEach
    void setUp() {
        mockResilientProvider = mock(ResilientAirportDataProvider.class);
        mockMetrics = mock(LookupMetrics.class);
        // Pass null cache for unit tests (service handles null cache gracefully)
        service = new AirportLookupService(mockResilientProvider, mockMetrics, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "AB", "ABCDE", "12", "ab!@", "KJFK!", " ", "K JFK"})
    void invalidIcaoCodes_shouldReturn400(String badIcao) {
        assertThatThrownBy(() -> service.lookup(badIcao))
                .isInstanceOf(InvalidIcaoException.class);
    }

    @Test
    void nullIcao_shouldReturn400() {
        assertThatThrownBy(() -> service.lookup(null))
                .isInstanceOf(InvalidIcaoException.class);
    }

    @Test
    void validIcao_callsResilientProvider() {
        AirportDetails expected = sampleAirport("KJFK");
        when(mockResilientProvider.fetchByIcao("KJFK")).thenReturn(expected);

        AirportDetails result = service.lookup("KJFK");

        assertThat(result).isEqualTo(expected);
        verify(mockResilientProvider).fetchByIcao("KJFK");
    }

    @Test
    void validIcaoIsNormalized() {
        AirportDetails expected = sampleAirport("KJFK");
        when(mockResilientProvider.fetchByIcao("KJFK")).thenReturn(expected);

        AirportDetails result = service.lookup("kjfk");

        assertThat(result).isEqualTo(expected);
        verify(mockResilientProvider).fetchByIcao("KJFK");
    }

    @Test
    void validIcaoWithWhitespace_isNormalized() {
        AirportDetails expected = sampleAirport("KJFK");
        when(mockResilientProvider.fetchByIcao("KJFK")).thenReturn(expected);

        AirportDetails result = service.lookup("  kjfk  ");

        assertThat(result).isEqualTo(expected);
        verify(mockResilientProvider).fetchByIcao("KJFK");
    }

    private AirportDetails sampleAirport(String icao) {
        return new AirportDetails(
                icao, "JFK", "John F Kennedy International",
                new AirportDetails.Location("New York", "New York", "QUEENS", "NY", "40.6399", "-73.7787"),
                13,
                new AirportDetails.Source("aviationapi.com", Instant.now(), null)
        );
    }
}
