# Local security setup

`dev-private-key.pem` / `dev-public-key.pem` – an RSA key pair **for local runs only**. It is in the repository on
purpose: the public half is served by the local WireMock (`scripts/wiremock/__files/jwks.json`), so only the local
stub trusts it. A real deployment points `JWK_SET_URI` / `JWT_ISSUER` at the real identity provider.

```bash
docker compose -f scripts/docker/compose.yaml up -d --wait
./gradlew bootRun --args='--spring.profiles.active=local'
TOKEN=$(java scripts/security/DevToken.java ADMIN)
curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/v1/products
curl -H "X-API-Key: dev-committee-key" localhost:8080/api/v1/reports/popular-products
```

Roles: `USER` (browse, place and read own orders), `ADMIN` (everything), `REPORTS` (API key of the Intergalactic Committee).
