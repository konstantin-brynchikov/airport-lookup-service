package com.airportlookup.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Standard error response envelope.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record ErrorResponse(
        @JsonProperty("error")
        ErrorBody error
) {
    public record ErrorBody(
            String code,
            String message,
            @JsonInclude(JsonInclude.Include.NON_NULL)
            Map<String, Object> details,
            @JsonProperty("trace_id")
            String traceId
    ) {}
}
