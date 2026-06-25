# Loan Origination Platform

A full-stack loan origination system built with Spring Boot microservices, Nuxt 3, Apache Kafka, PostgreSQL, and Redis.

---

## Architecture Overview

```
Browser (Nuxt 3 UI)
        |
        | HTTP (port 3000)
        v
LoanOriginationApp          <- Nuxt 3 / Vue 3 frontend (pnpm monorepo)
        |
        | HTTP (port 8080)
        v
LoanOrchestrationBFFAPI     <- Spring WebFlux BFF: JWT auth, Redis cache, rate limiting, GraphQL
        |
        | HTTP (port 8081)
        v
LoanOriginationAPI          <- Spring Web: JPA persistence, PostgreSQL
        |
        | HTTP (port 8082)
        v
LoanOriginationKafka        <- Spring Kafka: event publishing, DLQ handling
        |
        | Kafka (port 9092)
        v
Apache Kafka                <- loan-applications topic / loan-applications.DLT (DLQ)
```

---

## Prerequisites

| Tool | Version |
|------|---------|
| Docker Desktop | 24+ |
| Docker Compose | v2.20+ (bundled with Docker Desktop) |
| Java JDK | 17+ (local dev only) |
| Node.js | 22+ (local dev only) |
| pnpm | 9+ (local dev only) |

---

## Quick Start (Docker Compose)

```bash
# Clone the repo
git clone <repo-url>
cd LoanOrigination

# Start the entire stack (builds all images on first run)
docker compose up --build

# Or run in the background
docker compose up --build -d
```

Service startup order: `zookeeper` -> `kafka` -> `postgres` -> `redis` -> `loan-origination-kafka` -> `loan-origination-api` -> `bff` -> `ui`

The first build downloads all dependencies (~5-10 min). Subsequent builds use the Docker layer cache.

---

## Service URLs

| Service | URL | Notes |
|---------|-----|-------|
| UI | http://localhost:3000 | Nuxt 3 frontend |
| BFF | http://localhost:8080 | Spring WebFlux BFF |
| BFF Swagger UI | http://localhost:8080/swagger-ui.html | API docs |
| BFF GraphiQL | http://localhost:8080/graphiql | GraphQL explorer |
| BFF Health | http://localhost:8080/actuator/health | Includes Redis + CoreLoanApi checks |
| Loan API | http://localhost:8081 | Core persistence (internal) |
| Loan API Swagger | http://localhost:8081/swagger-ui.html | API docs |
| Loan API H2 Console | http://localhost:8081/h2-console | Dev only (disabled in Docker) |
| Loan API Health | http://localhost:8081/actuator/health | Includes DB + KafkaService checks |
| Kafka Service | http://localhost:8082 | Kafka publisher (internal) |
| Kafka Swagger | http://localhost:8082/swagger-ui.html | API docs |
| Kafka Health | http://localhost:8082/actuator/health | Includes Kafka broker check |
| Kafka broker | localhost:9092 | Use with kafka-ui or kafkacat |
| PostgreSQL | localhost:5432 | DB: loandb |
| Redis | localhost:6379 | Token cache + blacklist |

---

## Environment Variables

All defaults are set for local development. Override via `.env` file or shell exports before running `docker compose up`.

| Variable | Default | Description |
|----------|---------|-------------|
| `JWT_SECRET` | `change-me-...` | **Change in production.** HS256 signing key (min 256-bit) |
| `POSTGRES_USER` | `loanuser` | PostgreSQL username |
| `POSTGRES_PASSWORD` | `loanpass` | PostgreSQL password |
| `KAFKA_BOOTSTRAP_SERVERS` | `kafka:29092` | Internal Kafka address (Docker) |
| `KAFKA_TOPIC_LOAN_APPLICATIONS` | `loan-applications` | Main Kafka topic |
| `KAFKA_TOPIC_LOAN_APPLICATIONS_DLQ` | `loan-applications.DLT` | Dead Letter Topic |
| `NUXT_PUBLIC_API_BASE` | `http://localhost:8080/api/v1` | API base URL seen by the browser |

Create a `.env` file at the repo root to override any of these:

```dotenv
JWT_SECRET=my-super-secret-256-bit-key-here
POSTGRES_PASSWORD=securepassword
```

---

## Local Development (without Docker)

### 1. Start infrastructure only

```bash
docker compose up -d zookeeper kafka postgres redis
```

### 2. Run LoanOriginationKafka (port 8082)

```bash
cd LoanOriginationKafka
./gradlew bootRun
```

### 3. Run LoanOriginationAPI (port 8081)

```bash
cd LoanOriginationAPI
./gradlew bootRun
# H2 console: http://localhost:8081/h2-console  (JDBC URL: jdbc:h2:mem:loandb)
```

### 4. Run LoanOrchestrationBFFAPI (port 8080)

```bash
cd LoanOrchestrationBFFAPI
./gradlew bootRun
```

### 5. Run the UI (port 3000)

```bash
cd LoanOriginationApp
pnpm install
pnpm dev
```

---

## Running Tests

```bash
# BFF
cd LoanOrchestrationBFFAPI && ./gradlew test

# Core API
cd LoanOriginationAPI && ./gradlew test

# Kafka service (uses embedded Kafka)
cd LoanOriginationKafka && ./gradlew test
```

---

## Default Login

The BFF stub accepts any credentials. Use these to log in via the UI or Swagger:

```json
{ "email": "user@example.com", "password": "any-password" }
```

---

## Stopping the Stack

```bash
docker compose down          # stop containers, keep volumes
docker compose down -v       # stop containers AND delete all data volumes
```
