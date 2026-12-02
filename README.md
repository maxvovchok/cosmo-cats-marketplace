# Cosmo Cats Intergalactic Marketplace

Backend for the Cosmo Cats Intergalactic Marketplace – a shop of cosmic goods
(anti-gravity yarn balls, cosmic milk and so on).

Java 21, Spring Boot 4.1, Gradle.

## Run

```bash
docker compose -f scripts/docker/compose.yaml up -d   # WireMock stub of the exchange rate service on :8089
./gradlew bootRun                                     # API on :8080
```

- API contract: `src/main/resources/api-specs/cosmo-cats-product-api.yml`
- Products: `GET/POST /api/v1/products`, `GET/PUT/DELETE /api/v1/products/{id}`
- Price in another currency (third-party call through `RestClient`): `GET /api/v1/products/{id}/price?currency=EUR`

## Structure (Onion)

| Package | What lives there |
|---|---|
| `domain` | `Product`, `Category`, `Cart`, `Order` and the repository ports. No Spring. |
| `application` | Services (interface + implementation), business exceptions, ports to third parties |
| `infrastructure` | In-memory repositories (mock data), `RestClient` for the exchange rate service |
| `web` | Controllers, DTOs, MapStruct mapper, validation, RFC 9457 error handling |

## Branches

| Branch | PR base | What |
|---|---|---|
| `lab1-draft` | `main` | Lab 1, first attempt with typical smells, marked in self-review |
| `lab1-fixes` | `lab1-draft` | Lab 1, fixes for every self-review thread |
| `lab2-tests` | `lab1-fixes` | Lab 2, unit / controller / integration tests, CI, JaCoCo |

## Tests

```bash
./gradlew build    # unit tests (*Test), integration tests (*IT), JaCoCo report and the 80% per-file line coverage check
```

Coverage report: `build/reports/coverage/index.html`. CI runs the same build on every pull request.
