package com.airportlookup.error;

public final class InvalidIcaoException extends AirportLookupException {

    private final String icao;

    public InvalidIcaoException(String icao) {
        super("INVALID_ICAO", 400, "ICAO must match ^[A-Z0-9]{4}$");
        this.icao = icao;
    }

    public String getIcao() {
        return icao;
    }
}
