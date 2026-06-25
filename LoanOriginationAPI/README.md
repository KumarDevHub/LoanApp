# LoanOriginationAPI

Core persistence service for the Loan Origination platform.
Built with **Spring Boot 3.5.0 + Spring Web (MVC)** and **Spring Data JPA**.

---

## Responsibilities

- Persists loan applications to PostgreSQL (H2 in local/dev mode)
- Provides CRUD and status-transition endpoints consumed by the BFF
- Calls LoanOriginationKafka after each application save to publish events
- Kafka publish failures are logged but do not fail the HTTP response

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.5.0, Spring Web |
| Persistence | Spring Data JPA, Hibernate 6 |
| Database (dev) | H2 in-memory |
| Database (prod) | PostgreSQL 16 |
| API docs | SpringDoc OpenAPI 2.5.0 |
| Build | Gradle 9.2.0 |
| Java | 17 |

---

## Running Locally

H2 in-memory database is used by default - no external DB needed.

```bash
./gradlew bootRun
```

With PostgreSQL:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/loandb \
SPRING_DATASOURCE_USERNAME=loanuser \
SPRING_DATASOURCE_PASSWORD=loanpass \
./gradlew bootRun
```

H2 Console (dev only): http://localhost:8081/h2-console
- JDBC URL: `jdbc:h2:mem:loandb`
- Username: `sa` | Password: *(empty)*

---

## Key Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/loan-applications` | Submit new application (requires `X-User-Id` header) |
| GET | `/api/v1/loan-applications?userId={id}` | List applications for a user |
| GET | `/api/v1/loan-applications/{id}` | Get application by ID |
| PUT | `/api/v1/loan-applications/{id}/approve` | Approve application |
| PUT | `/api/v1/loan-applications/{id}/reject` | Reject application |
| GET | `/actuator/health` | Health (DB + KafkaService checks) |
| GET | `/swagger-ui.html` | Swagger UI |
| GET | `/api-docs` | OpenAPI JSON spec |

### Request example - POST `/api/v1/loan-applications`

```http
POST /api/v1/loan-applications
X-User-Id: user-123
Content-Type: application/json

{
  "requestedAmount": 50000.0,
  "tierType": "STANDARD",
  "purpose": "Home renovation",
  "metadata": {
    "fullName": "Jane Doe",
    "email": "jane@example.com",
    "annualIncome": 80000,
    "employmentStatus": "EMPLOYED"
  }
}
```

---

## Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8081` | HTTP port |
| `spring.datasource.url` | `jdbc:h2:mem:loandb` | Database URL |
| `kafka.service.url` | `http://localhost:8082` | LoanOriginationKafka base URL |
| `spring.jpa.hibernate.ddl-auto` | `update` | Schema management |
| `spring.h2.console.enabled` | `true` | H2 console (dev only) |

---

## Health Checks

`GET /actuator/health` returns:

```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP", "details": { "database": "H2" } },
    "kafkaService": { "status": "UP", "details": { "url": "http://localhost:8082" } },
    "ping": { "status": "UP" }
  }
}
```

---

## Building the Docker Image

```bash
docker build -t loan-origination-api:latest .
```
