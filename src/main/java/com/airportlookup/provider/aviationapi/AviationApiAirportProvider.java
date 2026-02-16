package com.airportlookup.provider.aviationapi;

import com.airportlookup.domain.AirportDetails;
import com.airportlookup.error.*;
import com.airportlookup.observability.LookupMetrics;
import com.airportlookup.provider.AirportDataProvider;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

/**
 * Fetches airport data from aviationapi.com.
 * <p>
 * The API endpoint GET /api/airport/{icao} returns a JSON object keyed by ICAO code,
 * with values being arrays of airport records.
 */
@Component
public class AviationApiAirportProvider implements AirportDataProvider {

    private static final Logger log = LoggerFactory.getLogger(AviationApiAirportProvider.class);
    private static final String PROVIDER_NAME = "aviationapi.com";
    private static final String AIRPORT_TYPE = "AIRPORT";

    private final WebClient webClient;
    private final LookupMetrics metrics;

    public AviationApiAirportProvider(WebClient aviationApiWebClient, LookupMetrics metrics) {
        this.webClient = aviationApiWebClient;
        this.metrics = metrics;
    }

    @Override
    public AirportDetails fetchByIcao(String icao) {
        Timer.Sample timerSample = metrics.startUpstreamTimer();

        try {
            Map<String, List<AviationApiAirportDto>> response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/airports")
                            .queryParam("apt", icao)
                            .build()
                    )
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            return Mono.error(new UpstreamRateLimitedException());
                        }
                        return Mono.error(new AirportNotFoundException(icao));
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, clientResponse ->
                            Mono.error(new UpstreamServerException(clientResponse.statusCode().value()))
                    )
                    .bodyToMono(new ParameterizedTypeReference<Map<String, List<AviationApiAirportDto>>>() {
                    })
                    .block();

            if (response == null || response.isEmpty()) {
                metrics.stopUpstreamTimer(timerSample, "not_found");
                throw new AirportNotFoundException(icao);
            }

            AviationApiAirportDto airportDto =
                    response.entrySet().stream()
                            .filter(e -> e.getKey() != null && e.getKey().equalsIgnoreCase(icao))
                            .map(Map.Entry::getValue)
                            .filter(Objects::nonNull)
                            .flatMap(list -> list.stream().filter(Objects::nonNull))
                            .filter(dto -> AIRPORT_TYPE.equals(dto.type()))
                            .findFirst()
                            .orElse(null);

            if (airportDto == null) {
                metrics.stopUpstreamTimer(timerSample, "not_found");
                throw new AirportNotFoundException(icao);
            }

            AirportDetails result = AviationApiMapper.toDomain(airportDto, PROVIDER_NAME);

            metrics.stopUpstreamTimer(timerSample, "success");
            log.debug("Fetched airport {} from upstream successfully", icao);

            return result;
        } catch (AirportLookupException e) {
            throw e;
        } catch (WebClientResponseException e) {
            metrics.stopUpstreamTimer(timerSample, "error");

            if (e.getStatusCode().value() == 429) {
                throw new UpstreamRateLimitedException();
            }
            throw new UpstreamServerException(e.getStatusCode().value());
        } catch (WebClientRequestException e) {
            metrics.stopUpstreamTimer(timerSample, "error");

            if (e.getCause() instanceof ConnectException || e.getCause() instanceof TimeoutException) {
                throw new UpstreamTimeoutException(e);
            }
            throw new UpstreamServerException("Upstream request failed: " + e.getMessage(), e);
        } catch (Exception e) {
            metrics.stopUpstreamTimer(timerSample, "error");

            if (e.getCause() instanceof TimeoutException) {
                throw new UpstreamTimeoutException(e);
            }
            throw new UpstreamServerException("Upstream call failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }
}
