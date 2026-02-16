package com.airportlookup.error;

public final class UpstreamServerException extends AirportLookupException {

    public UpstreamServerException(int statusCode) {
        super("UPSTREAM_UNAVAILABLE", 503, "Upstream provider returned error: " + statusCode);
    }

    public UpstreamServerException(String message, Throwable cause) {
        super("UPSTREAM_UNAVAILABLE", 503, message, cause);
    }
}
