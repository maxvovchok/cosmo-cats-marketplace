# Cosmo Cats Intergalactic Marketplace

Backend for the Cosmo Cats Intergalactic Marketplace – a shop of cosmic goods
(anti-gravity yarn balls, cosmic milk and so on).

Java 21, Spring Boot 4.1, Gradle.

## Run

```bash
docker compose -f scripts/docker/compose.yaml up -d --wait     # PostgreSQL on :5433, WireMock exchange rate stub on :8089
./gradlew bootRun --args='--spring.profiles.active=local'      # API on :8080, with demo data
```

Without the `local` profile only the schema and the reference categories are created.
`DB_URL`, `DB_USER`, `DB_PASSWORD` override the database connection.

- API contract: `src/main/resources/api-specs/cosmo-cats-product-api.yml`
- Products: `GET/POST /api/v1/products`, `GET/PUT/DELETE /api/v1/products/{id}`
- Price in another currency (third-party call through `RestClient`): `GET /api/v1/products/{id}/price?currency=EUR`
- Categories: `GET/POST /api/v1/categories`, `GET/PUT/DELETE /api/v1/categories/{id}`
- Orders (by order number, the natural id): `GET/POST /api/v1/orders`, `GET/DELETE /api/v1/orders/{orderNumber}`, `PUT /api/v1/orders/{orderNumber}/status`
- Report for the Intergalactic Committee: `GET /api/v1/reports/popular-products?since=2026-11-01T00:00:00Z&limit=10`
- Feature toggles: `GET /api/v1/cosmo-cats` (`feature.cosmoCats.enabled`), `GET /api/v1/kitty-products` (`feature.kittyProducts.enabled`)

## Database

PostgreSQL, schema by Liquibase (`src/main/resources/db/changelog`), Hibernate only validates it.
Tables in 3NF: `category`, `product`, `cosmo_cat`, `orders`, `order_item`; every table has its own id sequence.
The API never shows surrogate ids of products and orders: products are addressed by `reference` (UUID),
orders by `order_number` (`@NaturalId`).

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
| `lab2.1-feature-toggle` | `lab2-tests` | Lab 2.1, feature toggles with Spring AOP |
| `lab3-database` | `lab2.1-feature-toggle` | Lab 3, PostgreSQL, Liquibase, Spring Data JPA, Testcontainers |

## Tests

```bash
./gradlew build    # unit tests (*Test), integration tests (*IT, PostgreSQL in Testcontainers – needs Docker),
                   # JaCoCo report and the 80% per-file line coverage check
```

Coverage report: `build/reports/coverage/index.html`. CI runs the same build on every pull request.
