package com.airportlookup.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test that starts the full Spring context with WireMock
 * stubbing the upstream aviationapi.com.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AirportLookupIntegrationTest {

    static WireMockServer wireMock;

    @Autowired
    MockMvc mockMvc;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        WireMock.configureFor("localhost", wireMock.port());
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @BeforeEach
    void resetStubs() {
        wireMock.resetAll();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("app.provider.aviation-api.base-url", () -> "http://localhost:" + wireMock.port());
        // Disable cache for predictable test behavior
        registry.add("app.cache.enabled", () -> "false");
        // Fast timeouts for tests
        registry.add("app.http.connect-timeout-ms", () -> "2000");
        registry.add("app.http.read-timeout-ms", () -> "2000");
        // Disable retry for most tests (set high threshold)
        registry.add("resilience4j.retry.instances.aviationApi.maxAttempts", () -> "1");
        // Relax circuit breaker for tests
        registry.add("resilience4j.circuitbreaker.instances.aviationApi.minimumNumberOfCalls", () -> "100");
    }

    @Test
    @DisplayName("Happy path: GET /api/v1/airports/KJFK returns airport details")
    void happyPath_returnsAirportDetails() throws Exception {
        String upstreamResponse = """
                {
                  "KJFK": [
                    {
                      "type": "AIRPORT",
                      "icao_ident": "KJFK",
                      "faa_ident": "JFK",
                      "facility_name": "JOHN F KENNEDY INTL",
                      "elevation": "13",
                      "city": "NEW YORK",
                      "region": "New York",
                      "county": "QUEENS",
                      "state": "NY",
                      "latitude_sec": "40.6399",
                      "longitude_sec": "-73.7787",
                      "effective_date": "02/15/2026"
                    }
                  ]
                }
                """;

        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("KJFK"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(upstreamResponse)));

        mockMvc.perform(get("/api/v1/airports/KJFK")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.icao").value("KJFK"))
                .andExpect(jsonPath("$.faa").value("JFK"))
                .andExpect(jsonPath("$.name").value("JOHN F KENNEDY INTL"))
                .andExpect(jsonPath("$.location.city").value("NEW YORK"))
                .andExpect(jsonPath("$.location.region").value("New York"))
                .andExpect(jsonPath("$.location.county").value("QUEENS"))
                .andExpect(jsonPath("$.location.state").value("NY"))
                .andExpect(jsonPath("$.location.latitude").value("40.6399"))
                .andExpect(jsonPath("$.location.longitude").value("-73.7787"))
                .andExpect(jsonPath("$.elevationFt").value(13))
                .andExpect(jsonPath("$.source.provider").value("aviationapi.com"))
                .andExpect(jsonPath("$.source.retrievedAt").isNotEmpty());
    }

    @Test
    @DisplayName("Input normalization: lowercase icao is uppercased")
    void inputNormalization_lowercaseIsUppercased() throws Exception {
        String upstreamResponse = """
                {
                  "KLAX": [
                    {
                      "type": "AIRPORT",
                      "icao_ident": "KLAX",
                      "faa_ident": "LAX",
                      "facility_name": "LOS ANGELES INTL",
                      "elevation": "128",
                      "city": "LOS ANGELES",
                      "latitude_sec": "33.9425",
                      "longitude_sec": "-118.4080"
                    }
                  ]
                }
                """;

        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("KLAX"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(upstreamResponse)));

        mockMvc.perform(get("/api/v1/airports/klax"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.icao").value("KLAX"));
    }

    @Test
    @DisplayName("Invalid ICAO: returns 400 with error body")
    void invalidIcao_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/airports/XX")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_ICAO"))
                .andExpect(jsonPath("$.error.message").value(containsString("ICAO must match")))
                .andExpect(jsonPath("$.error.details.icao").value("XX"))
                .andExpect(jsonPath("$.error.trace_id").isNotEmpty());
    }

    @Test
    @DisplayName("Special characters in ICAO: returns 400")
    void specialCharsIcao_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/airports/K!@#"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_ICAO"));
    }

    @Test
    @DisplayName("Upstream 500: returns 503 UPSTREAM_UNAVAILABLE")
    void upstream500_returns503() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("KXYZ"))
                .willReturn(aResponse().withStatus(500)));

        mockMvc.perform(get("/api/v1/airports/KXYZ"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("UPSTREAM_UNAVAILABLE"))
                .andExpect(jsonPath("$.error.trace_id").isNotEmpty());
    }

    @Test
    @DisplayName("Upstream 429: returns 429 UPSTREAM_RATE_LIMITED")
    void upstream429_returns429() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("KORD"))
                .willReturn(aResponse().withStatus(429)));

        mockMvc.perform(get("/api/v1/airports/KORD"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("UPSTREAM_RATE_LIMITED"));
    }

    @Test
    @DisplayName("Upstream timeout: returns 504 UPSTREAM_TIMEOUT")
    void upstreamTimeout_returns504() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("KSFO"))
                .willReturn(aResponse()
                        .withFixedDelay(5000)
                        .withStatus(200)));

        mockMvc.perform(get("/api/v1/airports/KSFO"))
                .andExpect(status().is(anyOf(equalTo(504), equalTo(503))))
                .andExpect(jsonPath("$.error.trace_id").isNotEmpty());
    }

    @Test
    @DisplayName("Empty upstream response: returns 404 AIRPORT_NOT_FOUND")
    void emptyUpstreamResponse_returns404() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("ZZZZ"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));

        mockMvc.perform(get("/api/v1/airports/ZZZZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("AIRPORT_NOT_FOUND"));
    }

    @Test
    @DisplayName("Upstream returns empty array: returns 404")
    void upstreamEmptyArray_returns404() throws Exception {
        wireMock.stubFor(WireMock.get(urlPathEqualTo("/airports"))
                .withQueryParam("apt", equalTo("XXXX"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"XXXX\": []}")));

        mockMvc.perform(get("/api/v1/airports/XXXX"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("AIRPORT_NOT_FOUND"));
    }
}
