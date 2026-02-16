package com.airportlookup.error;

public final class AirportNotFoundException extends AirportLookupException {

    public AirportNotFoundException(String icao) {
        super("AIRPORT_NOT_FOUND", 404, "No airport found for ICAO code: " + icao);
    }
}
