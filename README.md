# Tiffin Delivery (Spring Boot 4.1 + RestTemplate)

A small Backend Badi project: our tiffin center books **delivery riders** through a delivery partner's REST API, using **RestTemplate**.

```
 Postman / curl
      │
      ▼
 /api/deliveries ──► DeliveryController ──► DeliveryPartnerClient ──RestTemplate──► /partner-api/v1/...
 (our API)                                   (X-Api-Key header,                       FakePartnerApiController
                                              timeouts, logging,                      ("another company's server",
                                              error handler)                           same app for the demo)
```

| | |
|---|---|
| Spring Boot | 4.1.3 |
| Java | 25 |
| HTTP client | `RestTemplate` built with `RestTemplateBuilder` (`spring-boot-starter-restclient`) |
| RestTemplate features used | `baseUri`, `defaultHeader`, `connectTimeout`/`readTimeout`, `ClientHttpRequestInterceptor`, `ResponseErrorHandler`, `postForObject`, `getForObject` with URI variables, `exchange` + `ParameterizedTypeReference` |
| Database | none (the partner keeps the deliveries) |

## Run

Requirements: JDK 25. Nothing else: the fake partner API runs inside the same app.

```bash
mvn spring-boot:run        # or run DeliveryApplication in IntelliJ
```

| Try this | Result |
|---|---|
| `curl -i -X POST http://localhost:8080/api/deliveries -H "Content-Type: application/json" -d '{"orderId":1,"customerName":"Ravi","address":"Ameerpet, Hyderabad"}'` | **201**, rider Raju assigned, `deliveryId` `QR-101` |
| `curl http://localhost:8080/api/deliveries/QR-101` | **200**, tracking info |
| `curl http://localhost:8080/api/deliveries/riders` | **200**, JSON array of riders |
| `curl -i http://localhost:8080/api/deliveries/QR-999` | **404** ProblemDetail (partner said 404) |
| POST with `"address":"far away village"` | **503** after ~2 s (partner is slow → read timeout) |
| Set `partner.api-key=wrong` and restart, then call any endpoint | **503** (partner answered 401) |

The log shows every partner call:
```
Partner API POST http://localhost:8080/partner-api/v1/deliveries → 201 CREATED (35 ms)
```

**Windows PowerShell:** use `curl.exe` (not `curl`), and for the POST put the JSON in a file: `curl.exe -i -X POST http://localhost:8080/api/deliveries -H "Content-Type: application/json" --data "@delivery.json"`. Or use Postman.

## Tests

```bash
mvn clean verify
```
- `DeliveryPartnerClientTest`: `@RestClientTest` + `MockRestServiceServer` pretends to be the partner (5 tests)
- `DeliveryControllerTest`: our API with MockMvc, client mocked (4 tests)
- `FakePartnerApiControllerTest`: the fake partner's API-key check (2 tests)
