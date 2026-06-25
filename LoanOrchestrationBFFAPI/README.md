# LoanOrchestrationBFFAPI

Backend-For-Frontend (BFF) service for the Loan Origination platform.
Built with **Spring Boot 3.5.0 + Spring WebFlux** (reactive/non-blocking).

---

## Responsibilities

- **JWT Authentication** - issues HS256 tokens on login; validates on every protected request
- **Token Blacklisting** - stores `jti` claims in Redis on logout
- **Redis Caching** - caches loan application reads; invalidates on status changes
- **Rate Limiting** - sliding-window per-IP limiter backed by Redis INCR/EXPIRE
- **GraphQL** - Spring GraphQL endpoint with custom `DateTime` scalar
- **CORS** - global Spring Security CORS configuration
- **Proxy to Core API** - all loan application CRUD is forwarded to LoanOriginationAPI

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.5.0, Spring WebFlux |
| Security | Spring Security OAuth2 Resource Server, JJWT 0.12.3 |
| Cache / Blacklist | Redis (Lettuce reactive client) |
| API docs | SpringDoc OpenAPI 2.5.0 (webflux-ui) |
| GraphQL | Spring GraphQL |
| Build | Gradle 9.2.0 |
| Java | 17 |

---

## Running Locally

**Prerequisites:** Redis running on `localhost:6379`

```bash
./gradlew bootRun
```

Or with a custom JWT secret:

```bash
JWT_SECRET=my-256-bit-secret ./gradlew bootRun
```

---

## Key Endpoints

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/api/v1/auth/login` | None | Exchange credentials for JWT |
| POST | `/api/v1/auth/refresh` | None | Refresh access token |
| POST | `/api/v1/auth/logout` | Bearer | Blacklist the current token |
| GET | `/api/v1/auth/validate` | Bearer | Validate a token |
| GET | `/api/v1/loans/applications` | Bearer | List user's applications |
| POST | `/api/v1/loans/applications` | Bearer | Submit new application |
| GET | `/api/v1/loans/applications/{id}` | Bearer | Get application by ID |
| PUT | `/api/v1/loans/applications/{id}/approve` | Bearer (ADMIN) | Approve application |
| PUT | `/api/v1/loans/applications/{id}/reject` | Bearer (ADMIN) | Reject application |
| POST | `/graphql` | None | GraphQL endpoint |
| GET | `/graphiql` | None | GraphQL browser IDE |
| GET | `/actuator/health` | None | Health (Redis + CoreLoanApi) |
| GET | `/swagger-ui.html` | None | Swagger UI |
| GET | `/api-docs` | None | OpenAPI JSON spec |

---

## Configuration

Key properties in `src/main/resources/application.properties`:

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8080` | HTTP port |
| `jwt.secret` | `change-me-...` | HS256 signing key |
| `jwt.expiration-ms` | `3600000` | Access token TTL (1 hour) |
| `spring.data.redis.host` | `localhost` | Redis host |
| `core.loan.api.url` | `http://localhost:8081` | LoanOriginationAPI base URL |
| `rate-limit.requests-per-minute` | `60` | Requests allowed per IP per minute |

---

## Health Checks

`GET /actuator/health` returns:

```json
{
  "status": "UP",
  "components": {
    "coreLoanApi": { "status": "UP", "details": { "url": "http://localhost:8081" } },
    "redis": { "status": "UP" },
    "ping": { "status": "UP" }
  }
}
```

---

## Building the Docker Image

```bash
docker build -t loan-bff:latest .
```
