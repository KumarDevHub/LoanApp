# Loan Origination Platform - High Level Design

## 1. Overview

The Loan Origination Platform is a distributed, event-driven system that allows customers to submit loan applications through a web interface. Applications are persisted to a database and published to an Apache Kafka topic for downstream processing.

---

## 2. System Architecture

```
+------------------+
|  Customer Browser|
+--------+---------+
         |  HTTPS  (port 3000)
         v
+------------------+         pnpm monorepo (shared / auth / web)
| LoanOriginationApp|         Nuxt 3 + Vue 3 + Pinia
+--------+---------+
         |  HTTP   (port 8080)
         v
+------------------------------+
| LoanOrchestrationBFFAPI      |   Spring Boot 3.5 / WebFlux
|                              |   - JWT auth (HS256 via JJWT)
|  +--------+  +----------+   |   - Redis token blacklist + cache
|  | Auth   |  | Loan Ops |   |   - Rate limiting (Redis sliding window)
|  | /auth  |  | /loans   |   |   - GraphQL (Spring GraphQL)
|  +--------+  +----------+   |   - Proxies to Core API
+---------------+--------------+
                |  HTTP   (port 8081)
                v
+------------------------------+
| LoanOriginationAPI           |   Spring Boot 3.5 / Web MVC
|                              |   - JPA persistence (H2 / PostgreSQL)
|  LoanApplication entity      |   - Metadata stored as JSON column
|  CRUD + status transitions   |   - Calls Kafka service after save
+---------------+--------------+
                |  HTTP   (port 8082)
                v
+------------------------------+
| LoanOriginationKafka         |   Spring Boot 3.5 / Spring Kafka
|                              |   - Publishes to loan-applications topic
|  Producer + Consumer + DLQ   |   - DLT for unprocessable messages
+---------------+--------------+
                |  Kafka  (port 9092)
                v
+------------------------------+
|  Apache Kafka                |
|  loan-applications  (3 parts)|
|  loan-applications.DLT      |
+------------------------------+

Supporting infrastructure:
  Redis       (port 6379)  -- BFF token blacklist + cache
  PostgreSQL  (port 5432)  -- LoanOriginationAPI persistence
  Zookeeper   (port 2181)  -- Kafka coordination
```

---

## 3. Component Summary

| Service | Port | Role | Key Technology |
|---------|------|------|---------------|
| LoanOriginationApp | 3000 | Customer-facing SPA | Nuxt 3, Vue 3, Pinia |
| LoanOrchestrationBFFAPI | 8080 | Auth gateway + orchestrator | Spring WebFlux, Redis, JWT |
| LoanOriginationAPI | 8081 | Persistence layer | Spring MVC, JPA, PostgreSQL |
| LoanOriginationKafka | 8082 | Event publisher | Spring Kafka, DLQ |
| Redis | 6379 | Cache + token blacklist | Redis 7 |
| PostgreSQL | 5432 | Relational data store | PostgreSQL 16 |
| Apache Kafka | 9092 | Event streaming | Confluent CP Kafka 7.6 |

---

## 4. Request Flow - Submit Loan Application

```
Customer              UI              BFF              Core API         Kafka Svc        Kafka
   |                  |               |                    |                |               |
   |-- Fill form ----->|               |                    |                |               |
   |                  |-- POST /loans/applications -------->|                |               |
   |                  |               |-- POST /api/v1/loan-applications --->|               |
   |                  |               |                    |-- save to DB    |               |
   |                  |               |                    |                |               |
   |                  |               |                    |-- POST /api/v1/events/loan-app->|
   |                  |               |                    |                |-- publish ---->|
   |                  |               |                    |<-- 202 Accepted-|               |
   |                  |               |<--- 201 Created ----|               |               |
   |                  |<-- 201 resp --|               |                    |               |
   |<-- Show success--|               |                    |                |               |
```

---

## 5. Authentication Flow

```
POST /api/v1/auth/login  { email, password }
        |
        v (BFF stub accepts any credentials for now)
BFF generates JWT:
  - sub: userId (UUID)
  - email, name, role claims
  - jti: UUID (for blacklist)
  - exp: now + 1 hour
        |
        v
{ accessToken, refreshToken, expiresIn }
        |
UI stores token in Pinia store / localStorage
        |
All subsequent requests:
  Authorization: Bearer <accessToken>
        |
BFF SecurityWebFilterChain:
  1. BlacklistTokenWebFilter  -- checks jti in Redis
  2. NimbusReactiveJwtDecoder -- validates HS256 signature + expiry
  3. JwtAuthenticationConverter -- extracts role as GrantedAuthority
  4. @PreAuthorize on controllers
```

---

## 6. Kafka DLQ Error Handling

```
Message arrives at loan-applications topic
        |
LoanApplicationConsumer.consume()
        |
        +-- validateEvent() fails (missing fields)
        |         |
        |         v IllegalArgumentException (non-retryable)
        |         |
        +-- processEvent() fails (transient error)
                  |
                  v RuntimeException (retryable)
                  |
         DefaultErrorHandler
                  |
         ExponentialBackOff: 1s -> 2s -> 4s (max 3 retries)
                  |
         All retries exhausted OR non-retryable
                  |
                  v
         DeadLetterPublishingRecoverer
                  |
                  v
         loan-applications.DLT
         (with kafka_dlt-* diagnostic headers)
                  |
                  v
         DlqMonitorConsumer logs full context
         (TODO: alert Slack / increment Micrometer counter)
```

---

## 7. Data Model

### LoanApplication (PostgreSQL / H2)

| Column | Type | Notes |
|--------|------|-------|
| application_id | VARCHAR(36) PK | UUID |
| user_id | VARCHAR | From BFF JWT sub claim |
| status | VARCHAR | PENDING / APPROVED / REJECTED |
| requested_amount | DOUBLE | > 0 |
| tier_type | VARCHAR | BASIC / STANDARD / PREMIUM |
| purpose | VARCHAR | Optional description |
| metadata | TEXT (JSON) | Applicant personal + employment info |
| created_at | TIMESTAMP | Set on first persist |
| updated_at | TIMESTAMP | Updated on every save |

### Kafka Event - LoanApplicationEvent

| Field | Type | Notes |
|-------|------|-------|
| eventType | String | LOAN_APPLICATION_SUBMITTED |
| applicationId | String | UUID |
| userId | String | |
| status | String | |
| requestedAmount | Double | |
| tierType | String | |
| metadata | Map | Forwarded from DB record |
| createdAt | LocalDateTime | From DB record |
| timestamp | LocalDateTime | Time of event publication |

---

## 8. Security Considerations

- JWT secret must be rotated and stored in a secrets manager (not hardcoded) for production
- All inter-service communication should be on a private network (Docker internal bridge / Kubernetes namespace)
- LoanOriginationAPI and LoanOriginationKafka are not exposed to the public internet
- PostgreSQL credentials must be rotated via environment variables or vault injection
- Redis should be password-protected in production (set REDIS_PASSWORD)
- Rate limiting protects the BFF from abuse (60 req/min per IP by default)

---

## 9. Deployment

All services have multi-stage Docker images and are orchestrated via Docker Compose.
See `docker-compose.yml` at the repo root and each service's `Dockerfile`.

Production recommendations:
- Deploy on Kubernetes with separate namespaces for ingress (BFF/UI) and internal services
- Use Confluent Cloud or MSK for managed Kafka
- Use RDS PostgreSQL with automated backups
- Use ElastiCache Redis with TLS
- Add a real API Gateway (Kong, AWS API GW) in front of the BFF for mTLS + WAF
