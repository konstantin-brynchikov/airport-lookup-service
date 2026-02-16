package com.airportlookup.error;

public final class UpstreamTimeoutException extends AirportLookupException {

    public UpstreamTimeoutException(Throwable cause) {
        super("UPSTREAM_TIMEOUT", 504, "Upstream provider timed out", cause);
    }
}
