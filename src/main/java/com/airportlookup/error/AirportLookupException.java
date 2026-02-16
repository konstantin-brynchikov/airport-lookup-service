package com.airportlookup.error;

/**
 * Base exception for all airport lookup errors.
 */
public abstract sealed class AirportLookupException extends RuntimeException
        permits InvalidIcaoException, AirportNotFoundException,
                UpstreamTimeoutException, UpstreamRateLimitedException,
                UpstreamServerException, UpstreamUnavailableException {

    private final String errorCode;
    private final int httpStatus;

    protected AirportLookupException(String errorCode, int httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    protected AirportLookupException(String errorCode, int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
