# LoanOriginationAPI - High Level Design

## 1. Purpose

Owns the persistence of loan applications. The only service that writes to the database. Decoupled from Kafka directly -- it delegates event publishing to LoanOriginationKafka via a lightweight REST call.

---

## 2. Component Diagram

```
        HTTP :8081
BFF  ----------> LoanOriginationAPI
                        |
          +-------------+-------------+
          |                           |
  LoanApplicationController    KafkaServiceClient
  /api/v1/loan-applications       (RestTemplate)
          |                           |
  LoanApplicationService      LoanOriginationKafka :8082
          |
  LoanApplicationRepository
          |
      JPA / Hibernate
          |
   +------+-------+
   |               |
  H2 (dev)   PostgreSQL (prod)
```

---

## 3. Entity Design

```
LoanApplication
+------------------+--------------+----------+
| Field            | Type         | Notes    |
+------------------+--------------+----------+
| application_id   | VARCHAR(36)  | PK, UUID |
| user_id          | VARCHAR      | NOT NULL |
| status           | VARCHAR      | NOT NULL |
| requested_amount | DOUBLE       | NOT NULL |
| tier_type        | VARCHAR      | NOT NULL |
| purpose          | VARCHAR      | nullable |
| metadata         | TEXT (JSON)  | flexible |
| created_at       | TIMESTAMP    | auto-set |
| updated_at       | TIMESTAMP    | auto-set |
+------------------+--------------+----------+
```

`metadata` stores applicant personal details (name, address, employment, income) as a JSON blob using Hibernate 6's `@JdbcTypeCode(SqlTypes.JSON)`. This avoids a separate applicant table while preserving flexibility for schema evolution.

---

## 4. Status Lifecycle

```
           POST /loan-applications
                    |
                    v
                PENDING
               /       \
    PUT /approve         PUT /reject
          |                   |
       APPROVED            REJECTED
```

---

## 5. Kafka Integration (Best-Effort)

After successfully saving an application to the database:

```
LoanApplicationService.submit()
        |
        +-- repository.save(entity)  [transactional -- DB commit]
        |
        +-- kafkaServiceClient.publishLoanApplication(dto)
                   |
                   |-- POST http://loan-origination-kafka:8082/api/v1/events/loan-application
                   |
                   +-- success: log INFO
                   |
                   +-- failure: log ERROR, swallow exception
                               (DB record is already committed -- don't roll back)
```

Kafka publish failures are intentionally non-fatal. A future improvement is to use an outbox pattern (write event to DB atomically with the application, then relay to Kafka) for guaranteed delivery.

---

## 6. Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Spring Web (MVC, not WebFlux) | JDBC is inherently blocking; no benefit from reactive I/O here |
| H2 default, PostgreSQL in prod | Zero-setup local development; production-grade persistence in Docker/cloud |
| JSON metadata column | Avoids over-engineering a normalised applicant schema before requirements are stable |
| Kafka publish is best-effort | Application persistence must not fail due to a transient Kafka service issue |
| No auth on internal endpoints | Service-to-service trust via private network; add mTLS for production hardening |
