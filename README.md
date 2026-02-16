# Airport Lookup Service

A resilient, production-ready microservice that provides airport information by ICAO code, powered by [aviationapi.com](https://aviationapi.com).

## Features

- **REST API** — `GET /api/v1/airports/{icao}` with clean, documented JSON responses
- **Resilience** — Retry with exponential backoff + jitter, circuit breaker, client-side rate limiter (resilience4j)
- **Caching** — Optional in-memory Caffeine cache with TTL and max-size bounds
- **Observability** — Structured logging with trace IDs, Micrometer metrics, Spring Boot Actuator, Prometheus endpoint
- **API Documentation** — OpenAPI 3.0 / Swagger UI at `/swagger-ui.html`
- **Extensible** — Provider interface (`AirportDataProvider`) decouples business logic from upstream API specifics
- **Docker-ready** — Multi-stage Dockerfile and docker-compose

## Tech Stack

| Concern | Technology |
|---------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.4 |
| Build | Gradle |
| HTTP Client | Spring WebClient (Reactor Netty) |
| Resilience | resilience4j (retry, circuit breaker, rate limiter) |
| Cache | Caffeine |
| Observability | Micrometer + Spring Boot Actuator |
| API Docs | springdoc-openapi |
| Tests | JUnit 5, WireMock, MockMvc |

## Prerequisites

- **Java 21** (e.g., Eclipse Temurin)
- **Gradle** — wrapper included, no global install needed
- **Docker** (optional)

## Quick Start

### Run locally

```bash
./gradlew bootRun
```

The service starts on `http://localhost:8080`.

### Run tests

```bash
./gradlew test
```

### Build and run with Docker

```bash
docker build -t airport-lookup .
docker run -p 8080:8080 airport-lookup
```

Or with docker-compose:

```bash
docker-compose up --build
```

## API Usage

### Lookup airport by ICAO code

```bash
curl http://localhost:8080/api/v1/airports/KJFK
```

**Response (200 OK):**

```json
{
  "icao": "KJFK",
  "faa": "JFK",
  "name": "John F Kennedy International",
  "location": {
    "city": "New York",
    "region": "AEA",
    "county": "QUEENS",
    "state": "NY",
    "latitude": "40.6399N",
    "longitude": "73.7787W"
  },
  "elevationFt": 13,
  "source": {
    "provider": "aviationapi.com",
    "retrievedAt": "2026-02-15T10:00:00Z",
    "effectiveAt": "2026-02-15T10:00:00Z"
  }
}
```

Input is trimmed and uppercased automatically:

```bash
curl http://localhost:8080/api/v1/airports/klax   # Works — normalized to KLAX
```

### Error responses

All errors use a consistent format:

```bash
curl http://localhost:8080/api/v1/airports/XX
```

```json
{
  "error": {
    "code": "INVALID_ICAO",
    "message": "ICAO must match ^[A-Z0-9]{4}$",
    "details": { "icao": "XX" },
    "trace_id": "a1b2c3d4e5f6g7h8"
  }
}
```

| Error Code | HTTP Status | Condition |
|-----------|-------------|-----------|
| `INVALID_ICAO` | 400 | ICAO doesn't match `^[A-Z0-9]{4}$` |
| `AIRPORT_NOT_FOUND` | 404 | No data returned for valid ICAO |
| `UPSTREAM_RATE_LIMITED` | 429 | Upstream or client-side rate limit hit |
| `UPSTREAM_TIMEOUT` | 504 | Upstream didn't respond in time |
| `UPSTREAM_UNAVAILABLE` | 503 | Circuit breaker open or upstream 5xx |
| `INTERNAL_ERROR` | 500 | Unexpected server error |

### Actuator / health endpoints

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics
curl http://localhost:8080/actuator/prometheus
```

### Swagger UI

Open `http://localhost:8080/swagger-ui.html` in a browser.

## Configuration

All settings are configurable via environment variables:

| Variable | Default | Description |
|----------|---------|-------------|
| `SERVER_PORT` | `8080` | Server port |
| `AVIATION_API_BASE_URL` | `https://api.aviationapi.com/v1` | Upstream base URL |
| `AVIATION_API_TIMEOUT_MS` | `2500` | Read timeout (ms) |
| `AVIATION_API_CONNECT_TIMEOUT_MS` | `1000` | Connect timeout (ms) |
| `AVIATION_API_KEY` | *(empty)* | API key (placeholder; not currently required) |
| `RESILIENCE_RETRY_MAX_ATTEMPTS` | `3` | Max retry attempts |
| `RESILIENCE_RETRY_BACKOFF_MS` | `500` | Base backoff duration |
| `RESILIENCE_CB_FAILURE_RATE` | `50` | Circuit breaker failure rate threshold (%) |
| `RESILIENCE_CB_WINDOW_SIZE` | `20` | Circuit breaker sliding window size |
| `RESILIENCE_CB_WAIT_MS` | `30000` | Wait in open state (ms) |
| `RESILIENCE_CB_HALF_OPEN_CALLS` | `5` | Permitted calls in half-open state |
| `RESILIENCE_RL_LIMIT` | `50` | Rate limiter: calls per period |
| `RESILIENCE_RL_REFRESH_MS` | `1000` | Rate limiter: period duration (ms) |
| `RESILIENCE_RL_TIMEOUT_MS` | `500` | Rate limiter: timeout waiting for permit (ms) |
| `OTEL_ENABLED` | `false` | Enable OpenTelemetry tracing and OTLP export |
| `OTEL_EXPORTER_OTLP_METRICS_ENDPOINT` | `http://localhost:4318/v1/metrics` | OTLP metrics endpoint |
| `OTEL_EXPORTER_OTLP_TRACES_ENDPOINT` | `http://localhost:4318/v1/traces` | OTLP traces endpoint |
| `OTEL_TRACES_SAMPLER_PROBABILITY` | `1.0` | Trace sampling probability (0.0–1.0) |
| `CACHE_ENABLED` | `true` | Enable in-memory cache |
| `CACHE_TTL_SECONDS` | `600` | Cache entry TTL (10 min) |
| `CACHE_MAX_SIZE` | `1000` | Max cached entries |

## Architecture

```
┌─────────────┐     ┌──────────────┐     ┌──────────────────┐     ┌──────────────┐
│  Controller │────▶│    Service   │────▶│    Provider      │────▶│ aviationapi  │
│  (HTTP)     │     │  (Orchestr.) │     │  (Interface impl)│     │  .com        │
└─────────────┘     └──────────────┘     └──────────────────┘     └──────────────┘
       │                    │                      │
       ▼                    ▼                      ▼
   Validation         Resilience4j           WebClient +
   + Response         (retry, CB,            timeout config
     mapping           rate limiter)
                            │
                            ▼
                      Caffeine Cache
                      (optional fallback)
```

### Key design decisions

1. **Spring MVC + WebClient**: Controller uses blocking `ResponseEntity`, but upstream calls use reactive `WebClient` with `.block()` at the provider boundary. This keeps the controller layer simple while leveraging WebClient's superior timeout/connection management. A fully reactive stack would be preferred at higher scale.

2. **Provider abstraction**: `AirportDataProvider` interface allows swapping or adding data sources without touching business logic. The `AviationApiAirportProvider` is one implementation.

3. **Separate DTO layers**: Upstream DTOs (`AviationApiAirportDto`) are isolated from the domain model (`AirportDetails`) and API response (`AirportResponse`). Schema changes upstream won't leak into the API contract.

4. **Cache as resilience fallback**: When enabled, the Caffeine cache serves stale entries if the upstream is down (circuit open, timeout, 5xx). Cache is bounded and TTL-based; the service never relies on cache for correctness.

5. **Structured error contract**: Every error returns the same JSON shape with `code`, `message`, `details`, and `trace_id`. No error path returns an empty body or a different format.

### Resilience behavior

- **Retry**: 3 attempts with exponential backoff (500ms base × 2^n) + random jitter. Only retries timeouts, 5xx, and transient network errors. Does NOT retry 4xx (except 429 is surfaced as-is).
- **Circuit breaker**: Count-based sliding window (20 calls). Opens at 50% failure rate. Stays open 30s, then permits 5 half-open probes. When open, returns `503 UPSTREAM_UNAVAILABLE` or serves stale cache.
- **Rate limiter**: Client-side limit of 50 requests/second to avoid overwhelming the upstream. Excess requests get `429`.

### Upstream schema notes

The aviationapi.com `/api/airport/{icao}` endpoint returns a JSON object keyed by ICAO code, with values being arrays of airport records. The mapper extracts the first record from the array. Fields like `timezone` are not provided by this API and are returned as `null`. The upstream schema was handled defensively — unknown/missing fields map to `null`.

## Testing

| Test | Type | What it covers |
|------|------|---------------|
| `AirportLookupServiceTest` | Unit | ICAO validation (invalid codes → 400) |
| `AviationApiMapperTest` | Unit | DTO mapping (upstream → domain), null handling |
| `AirportLookupIntegrationTest` | Integration | Full Spring Boot + WireMock: happy path, input normalization, 400/404/429/503/504 scenarios |

Run all tests:

```bash
./gradlew test
```

## AI-Generated Code Disclosure

**All documentation and tests in this project were generated using [Claude Code](https://claude.com/claude-code)**, Anthropic's CLI tool for agentic coding.

## License

MIT
