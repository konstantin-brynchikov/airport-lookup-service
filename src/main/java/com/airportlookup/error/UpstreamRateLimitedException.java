package com.airportlookup.error;

public final class UpstreamRateLimitedException extends AirportLookupException {

    public UpstreamRateLimitedException() {
        super("UPSTREAM_RATE_LIMITED", 429, "Upstream provider rate limit exceeded");
    }
}
