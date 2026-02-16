package com.airportlookup.error;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Centralized exception handler producing consistent error responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidIcaoException.class)
    public ResponseEntity<ErrorResponse> handleInvalidIcao(InvalidIcaoException ex) {
        log.warn("Invalid ICAO input: {}", ex.getIcao());
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(),
                Map.of("icao", ex.getIcao()));
    }

    @ExceptionHandler(AirportNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(AirportNotFoundException ex) {
        log.info("Airport not found: {}", ex.getMessage());
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(UpstreamTimeoutException.class)
    public ResponseEntity<ErrorResponse> handleTimeout(UpstreamTimeoutException ex) {
        log.error("Upstream timeout: {}", ex.getMessage(), ex.getCause());
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(UpstreamRateLimitedException.class)
    public ResponseEntity<ErrorResponse> handleRateLimit(UpstreamRateLimitedException ex) {
        log.warn("Upstream rate limited");
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(UpstreamServerException.class)
    public ResponseEntity<ErrorResponse> handleUpstreamError(UpstreamServerException ex) {
        log.error("Upstream server error: {}", ex.getMessage(), ex.getCause());
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(UpstreamUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleUnavailable(UpstreamUnavailableException ex) {
        log.error("Upstream unavailable (circuit open): {}", ex.getMessage());
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), null);
    }

    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<ErrorResponse> handleCircuitBreaker(CallNotPermittedException ex) {
        log.error("Circuit breaker open: {}", ex.getMessage());
        return buildResponse(503, "UPSTREAM_UNAVAILABLE",
                "Upstream provider is unavailable (circuit breaker open)", null);
    }

    @ExceptionHandler(RequestNotPermitted.class)
    public ResponseEntity<ErrorResponse> handleClientRateLimit(RequestNotPermitted ex) {
        log.warn("Client-side rate limiter triggered: {}", ex.getMessage());
        return buildResponse(429, "UPSTREAM_RATE_LIMITED",
                "Too many requests — client-side rate limit exceeded", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return buildResponse(500, "INTERNAL_ERROR",
                "An unexpected error occurred", null);
    }

    private ResponseEntity<ErrorResponse> buildResponse(int status, String code, String message,
                                                         Map<String, Object> details) {
        String traceId = MDC.get("traceId");
        if (traceId == null) traceId = "unknown";
        var body = new ErrorResponse(new ErrorResponse.ErrorBody(code, message, details, traceId));
        return ResponseEntity.status(status).body(body);
    }
}
