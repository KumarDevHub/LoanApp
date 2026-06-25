# LoanOriginationKafka

Kafka event-publishing service for the Loan Origination platform.
Built with **Spring Boot 3.5.0 + Spring Kafka**.

---

## Responsibilities

- Accepts loan application events via REST from LoanOriginationAPI
- Publishes events to the `loan-applications` Kafka topic
- Routes unprocessable messages (poison pills) to the Dead Letter Topic (`loan-applications.DLT`)
- Audits every DLT message for operational visibility

---

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.5.0, Spring Web |
| Messaging | Spring Kafka, Apache Kafka |
| Error Handling | DefaultErrorHandler + DeadLetterPublishingRecoverer |
| API docs | SpringDoc OpenAPI 2.5.0 |
| Build | Gradle 9.2.0 |
| Java | 17 |

---

## Running Locally

**Prerequisites:** Kafka broker on `localhost:9092`

```bash
# Start Kafka with Docker Compose (infrastructure only)
docker compose up -d zookeeper kafka

# Run the service
./gradlew bootRun
```

---

## Key Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/events/loan-application` | Publish a loan application event to Kafka |
| GET | `/actuator/health` | Health (Kafka broker check) |
| GET | `/swagger-ui.html` | Swagger UI |
| GET | `/api-docs` | OpenAPI JSON spec |

### Request example - POST `/api/v1/events/loan-application`

```http
POST /api/v1/events/loan-application
Content-Type: application/json

{
  "applicationId": "abc-123",
  "userId": "user-456",
  "status": "PENDING",
  "requestedAmount": 50000.0,
  "tierType": "STANDARD",
  "createdAt": "2026-06-25T10:00:00"
}
```

Response: `202 Accepted`

---

## Kafka Topics

| Topic | Partitions | Retention | Purpose |
|-------|-----------|-----------|---------|
| `loan-applications` | 3 | 1 day (default) | Main event stream |
| `loan-applications.DLT` | 3 | 7 days | Dead Letter Topic for failed/invalid events |

---

## DLQ (Dead Letter Queue) Behaviour

| Error Type | Retried? | Destination |
|-----------|----------|-------------|
| `JsonParseException` | No | `loan-applications.DLT` immediately |
| `DeserializationException` | No | `loan-applications.DLT` immediately |
| `MessageConversionException` | No | `loan-applications.DLT` immediately |
| `IllegalArgumentException` (validation) | No | `loan-applications.DLT` immediately |
| Any other `RuntimeException` | Yes - 3x (1s/2s/4s) | `loan-applications.DLT` after exhaustion |

DLT messages carry diagnostic headers:
- `kafka_dlt-exception-message` - error description
- `kafka_dlt-exception-fqcn` - exception class
- `kafka_dlt-original-topic/partition/offset` - source coordinates

---

## Configuration

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8082` | HTTP port |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker |
| `kafka.topic.loan-applications` | `loan-applications` | Main topic name |
| `kafka.topic.loan-applications-dlq` | `loan-applications.DLT` | DLT topic name |
| `spring.kafka.consumer.group-id` | `loan-origination-group` | Consumer group |

---

## Health Checks

`GET /actuator/health` returns:

```json
{
  "status": "UP",
  "components": {
    "kafkaBroker": { "status": "UP", "details": { "clusterId": "...", "brokerCount": 1 } },
    "ping": { "status": "UP" }
  }
}
```

---

## Building the Docker Image

```bash
docker build -t loan-origination-kafka:latest .
```
