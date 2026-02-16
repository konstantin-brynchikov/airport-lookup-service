package com.airportlookup.controller;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.error.ErrorResponse;
import com.airportlookup.service.AirportLookupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for airport lookup by ICAO code.
 */
@RestController
@RequestMapping("/api/v1/airports")
@Tag(name = "Airport Lookup", description = "Look up airport details by ICAO code")
public class AirportController {

    private static final Logger log = LoggerFactory.getLogger(AirportController.class);

    private final AirportLookupService lookupService;

    public AirportController(AirportLookupService lookupService) {
        this.lookupService = lookupService;
    }

    @GetMapping(value = "/{icao}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get airport by ICAO code",
            description = "Returns airport details for a valid 4-character ICAO code. Input is trimmed and uppercased.",
            parameters = @Parameter(name = "icao", description = "4-character ICAO airport code", example = "KJFK"),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Airport found",
                            content = @Content(schema = @Schema(implementation = AirportResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid ICAO code",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Airport not found",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "429", description = "Rate limited",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "503", description = "Upstream unavailable",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "504", description = "Upstream timeout",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    public ResponseEntity<AirportResponse> getAirport(@PathVariable String icao) {
        log.info("Airport lookup request for ICAO: {}", icao);

        AirportDetails details = lookupService.lookup(icao);
        AirportResponse response = AirportResponseMapper.toResponse(details);
        return ResponseEntity.ok(response);
    }
}
