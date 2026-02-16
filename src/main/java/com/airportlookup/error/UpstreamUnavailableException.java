package com.airportlookup.error;

public final class UpstreamUnavailableException extends AirportLookupException {

    public UpstreamUnavailableException(Throwable cause) {
        super("UPSTREAM_UNAVAILABLE", 503, "Upstream provider is unavailable (circuit breaker open)", cause);
    }
}
