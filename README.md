# Tiffin Delivery (Spring Boot 4.2 + RestClient)

Backend Badi demo that books **delivery riders** through a delivery partner REST API using
**`RestClient`**. The app exposes its own delivery API and includes a simulated partner API
on the same server, so no external services or databases are required.

```text
Postman / curl
      |
      v
GET /api/deliveries/*  --------------+
POST /api/deliveries                 |
                                     v
                         DeliveryController
                                     |
                                     v
                         DeliveryPartnerClient
                                     |
                         RestClient with:
                         - X-Api-Key header
                         - connection/read timeouts
                         - request logging
                         - HTTP error handling
                                     |
                                     v
                         /partner-api/v1/*
                                     |
                                     v
                         FakePartnerApiController
                         (simulated partner server)
```

| | |
|---|---|
| Spring Boot | 4.2.0 |
| Java | 25 |
| HTTP client | `RestClient` built with `RestClient.Builder` (`spring-boot-starter-restclient`) |
| REST APIs | `spring-boot-starter-webmvc` |
| Validation | `spring-boot-starter-validation` |
| Monitoring | Spring Boot Actuator |
| OpenTelemetry | `spring-boot-starter-opentelemetry` |
| Local observability | Grafana OTLP LGTM stack (`compose.yaml`) |
| Database | None (deliveries are kept in memory by the fake partner) |

## What this project demonstrates

- Building a configured `RestClient` with `RestClient.Builder`
- Setting a partner base URI and API-key header once
- Configuring partner calls with Spring Boot HTTP service groups
- Logging partner method, URL, status, and elapsed time
- Converting partner `4xx`/`5xx` responses into application exceptions
- Mapping partner failures to RFC 7807 `ProblemDetail` responses
- Calling an external-style API by HTTP while keeping it in-process for the demo
- Using fluent `post().retrieve().body(...)` and `get().retrieve().body(...)` calls
- Using `ParameterizedTypeReference` for JSON array responses
- Testing `RestClient` calls with `MockRestServiceServer`
- Using `MockMvc` and mocked partner clients in controller tests
- Exporting application traces, metrics, and logs over OTLP HTTP
- Creating custom Micrometer observations with `@Observed`
- Correlating Logback messages with trace and span IDs
- Running a local Grafana observability stack with Docker Compose
- [Upgrade safety net: properties migrator, CI check & upgrade checklist](UPGRADE-SAFETY-NET.md)

## API endpoints

### Own application API

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/deliveries` | Book a rider for a delivery |
| `GET` | `/api/deliveries/{deliveryId}` | Track a delivery |
| `GET` | `/api/deliveries/riders` | List available and unavailable riders |

### Simulated partner API

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/partner-api/v1/deliveries` | Create a partner delivery |
| `GET` | `/partner-api/v1/deliveries/{id}` | Get partner delivery status |
| `GET` | `/partner-api/v1/riders` | List partner riders |

All partner endpoints require `X-Api-Key: tiffin-secret-key`.

## Run

Requirements: JDK 25 and Maven.

The fake partner runs inside the application, so no Docker or database setup is needed.

```bash
mvn spring-boot:run        # or run DeliveryApplication in IntelliJ
```

Once started, the app listens on `http://localhost:8080`.

## OpenTelemetry observability

### Run the application and observability stack with Docker Compose

Build the application container image with Spring Boot Buildpacks:

```bash
mvn spring-boot:build-image
docker compose up -d
```

The Compose file starts the `backendbadi/tiffin-delivery:1.0.0` application image and
the Grafana LGTM stack. It configures the application to send OTLP data to
`http://lgtm:4318` inside the Docker network.

Open `http://localhost:3000` for Grafana and `http://localhost:8080/actuator/health`
for application health.

Stop and remove the containers with:

```bash
docker compose down
```

### Run the application locally

Start the local Grafana LGTM container and the Spring Boot application separately:

```bash
docker compose up -d lgtm
mvn spring-boot:run
```

The app sends traces, metrics, and logs to the OTLP HTTP endpoint
`http://localhost:4318`. Spring Boot adds the signal-specific `/v1/traces`,
`/v1/metrics`, and `/v1/logs` paths.

| Signal | Spring Boot behavior |
|---|---|
| Traces | 100% request sampling creates a trace for each HTTP request and instrumented partner call |
| Metrics | Observations are exported every 10 seconds |
| Logs | Logback messages are exported by the OpenTelemetry appender and include trace correlation |
| Tags | Every observation has the `region=hyderabad` low-cardinality key/value |

The following custom observations are created by `@Observed` in
`DeliveryPartnerClient`:

- `tiffin.delivery.booking` (`contextualName: book-delivery`)
- `tiffin.delivery.tracking` (`contextualName: track-delivery`)
- `tiffin.delivery.riders` (`contextualName: available-riders`)

These observations also include `partner=quickrider`. Console and exported logs include
correlation values in the following format:

```text
[trace=<trace-id> span=<span-id>]
```

## Try it

| Request | Result |
|---|---|
| `curl -i -X POST http://localhost:8080/api/deliveries -H "Content-Type: application/json" -d '{"orderId":1,"customerName":"Ravi","address":"Ameerpet, Hyderabad"}'` | **201**: rider Raju is assigned and `QR-101` is returned on the first booking |
| `curl http://localhost:8080/api/deliveries/QR-101` | **200**: delivery tracking information |
| `curl http://localhost:8080/api/deliveries/riders` | **200**: JSON array of partner riders |
| `curl -i http://localhost:8080/api/deliveries/QR-999` | **404**: `ProblemDetail` response from partner not-found handling |
| POST with `"address":"far away village"` | **503** after about 2 seconds: the simulated partner waits 3 seconds, exceeding the read timeout |
| Set `partner.api-key=wrong` and restart, then call an endpoint | **503**: the partner rejects the request with `401` |
| POST with missing or blank fields | **400**: Jakarta Bean Validation error |
| `curl http://localhost:8080/actuator/health` | **200**: application health |

The partner logging interceptor writes one entry per outbound call:

```text
Partner API POST http://localhost:8080/partner-api/v1/deliveries -> 201 CREATED (35 ms)
```

**Windows PowerShell:** use `curl.exe` (not `curl`), and for the POST put the JSON in a file: `curl.exe -i -X POST http://localhost:8080/api/deliveries -H "Content-Type: application/json" --data "@delivery.json"`. Or use Postman.

## Configuration

Settings are in `src/main/resources/application.properties`.

| Property | Default | Purpose |
|---|---|---|
| `server.port` | `8080` | Application port |
| `partner.base-url` | `http://localhost:8080/partner-api` | Partner API base URI |
| `partner.api-key` | `tiffin-secret-key` | Outbound `X-Api-Key` value |
| `spring.http.clients.connect-timeout` | `2s` | Default HTTP client connection timeout |
| `spring.http.clients.read-timeout` | `2s` | Default HTTP client response timeout |
| `spring.http.serviceclient.partner.base-url` | `http://localhost:8080/partner-api` | Partner HTTP service-group base URL |
| `spring.http.serviceclient.partner.read-timeout` | `2s` | Partner service-group response timeout |
| `fake-partner.api-key` | `tiffin-secret-key` | API key expected by the fake partner |
| `management.opentelemetry.otlp.endpoint` | `http://localhost:4318` | OTLP HTTP base endpoint for traces, metrics, and logs |
| `management.tracing.sampling.probability` | `1.0` | Trace sampling probability (`1.0` records every request) |
| `management.otlp.metrics.export.step` | `10s` | Metrics export interval |
| `management.observations.key-values.region` | `hyderabad` | Low-cardinality key/value added to observations |
| `management.tracing.mdc.trace-id-key` | `trace` | MDC key used for trace IDs in console and logback logs |
| `management.tracing.mdc.span-id-key` | `span` | MDC key used for span IDs in console and logback logs |
| `management.observations.conventions` | `open-telemetry` | Uses OpenTelemetry semantic conventions for observations |
| `management.observations.annotations.enabled` | `true` | Enables `@Observed` method instrumentation |

Changing `partner.api-key` causes outbound calls to receive `401` from the fake partner.
The partner error handler converts that response to `503 Service Unavailable` for the own API.
An address containing `far away` intentionally causes the partner to delay for 3 seconds.
This can be used to demonstrate timeout behavior when timeout settings are wired into the HTTP client.

## Tests

```bash
mvn clean verify
```

| Test class | Coverage |
|---|---|
| `DeliveryPartnerClientTest` | Partner headers, JSON, URI variables, JSON arrays, 404/5xx, and timeout handling |
| `DeliveryControllerTest` | Own API responses, validation, 404, and 503 `ProblemDetail` handling |
| `FakePartnerApiControllerTest` | Fake partner API-key protection and successful booking |

## Spring Boot 4.2 and RestClient migration

This repository targets Spring Boot 4.2 and uses `RestClient` instead of `RestTemplate`.
The partner API contract and application endpoints remain unchanged. Key migration differences:

- `RestTemplateBuilder` is replaced by Spring Boot's `RestClient.Builder` and HTTP service groups
- Partner HTTP group configuration uses `RestClientHttpServiceGroupConfigurer`
- `baseUri(...)` is replaced by the partner service-group base URL configuration
- `postForObject(...)`/`getForObject(...)` become fluent `post().retrieve().body(...)`/`get().retrieve().body(...)`
- `exchange(...)` with `ParameterizedTypeReference` is replaced by the same type reference passed to `retrieve().body(...)`
- `ResponseErrorHandler` is replaced by `RestClient.ResponseSpec.ErrorHandler`
- `MockRestServiceServer` remains the partner-API testing mechanism
