# LoanOriginationKafka - High Level Design

## 1. Purpose

Decouples event publishing from the core persistence layer. LoanOriginationAPI calls this service via REST, and this service is responsible for all Kafka producer configuration, retry logic, partitioning strategy, and DLQ routing.

---

## 2. Component Diagram

```
         HTTP :8082
Core API ---------> LoanEventController
                          |
                    LoanEventService
                    (enriches with eventType + timestamp)
                          |
                  LoanApplicationProducer
                  (KafkaTemplate<String, LoanApplicationEvent>)
                          |
                    Kafka Broker :9092
                          |
              +-----------+------------+
              |                        |
     loan-applications          loan-applications.DLT
     (main topic, 3 parts)      (DLQ, 3 parts, 7-day retention)
              |                        |
   LoanApplicationConsumer      DlqMonitorConsumer
   (audit + downstream logic)   (logs + TODO: alerts)
```

---

## 3. Producer Configuration

| Setting | Value | Reason |
|---------|-------|--------|
| Key serializer | StringSerializer | applicationId string key |
| Value serializer | JsonSerializer | JSON event payload |
| Partition key | `applicationId` | All events for same application land on same partition (ordering) |
| `enable.idempotence` | true | Prevents duplicates on broker retry |
| `acks` | all | Waits for all in-sync replicas before acknowledging |
| Type headers | false | Avoids coupling consumers to sender class names |

---

## 4. Consumer Configuration

| Setting | Value | Reason |
|---------|-------|--------|
| Ack mode | `MANUAL_IMMEDIATE` | Offset committed only after successful `acknowledgment.acknowledge()` |
| `auto-offset-reset` | earliest | Processes all historical messages on new consumer group |
| Trusted packages | `com.loanorigination.kafka.dto` | Prevents arbitrary class deserialization |

---

## 5. DLQ / Error Handling Flow

```
Message consumed from loan-applications
          |
   LoanApplicationConsumer.consume()
          |
   validateEvent()  <-- throws IllegalArgumentException for bad payloads
          |
   processEvent()   <-- may throw RuntimeException for transient failures
          |
   acknowledgment.acknowledge()  <-- offset committed only on success
```

On exception, `DefaultErrorHandler` applies:

```
Non-retryable exceptions:               Retryable exceptions:
  JsonParseException                      Any other RuntimeException
  DeserializationException
  MessageConversionException               Retry 1 (after 1s)
  ClassCastException                       Retry 2 (after 2s)
  IllegalArgumentException                 Retry 3 (after 4s)
          |                                     |
          |                               All retries exhausted
          v                                     |
  DeadLetterPublishingRecoverer  <--------------+
          |
  Publishes to loan-applications.DLT
  with diagnostic headers:
    kafka_dlt-exception-message
    kafka_dlt-exception-fqcn
    kafka_dlt-exception-stacktrace
    kafka_dlt-original-topic
    kafka_dlt-original-partition
    kafka_dlt-original-offset
    kafka_dlt-original-timestamp
          |
  DlqMonitorConsumer reads and logs full context
```

---

## 6. Topic Design

| Topic | Partitions | Retention | Replication |
|-------|-----------|-----------|-------------|
| `loan-applications` | 3 | 1 day | 1 (dev) / 3 (prod) |
| `loan-applications.DLT` | 3 | 7 days | 1 (dev) / 3 (prod) |

Partition count matches between main topic and DLT so the recoverer can preserve original partition affinity.

---

## 7. Kafka Event Schema

```json
{
  "eventType": "LOAN_APPLICATION_SUBMITTED",
  "applicationId": "550e8400-e29b-41d4-a716-446655440000",
  "userId": "user-123",
  "status": "PENDING",
  "requestedAmount": 50000.0,
  "tierType": "STANDARD",
  "purpose": "Home renovation",
  "metadata": { "fullName": "Jane Doe", "annualIncome": 80000 },
  "createdAt": "2026-06-25T10:00:00",
  "timestamp": "2026-06-25T10:00:01"
}
```

---

## 8. Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| REST intake (not direct Kafka producer in Core API) | Core API stays decoupled from Kafka client library; Kafka service can evolve independently |
| `applicationId` as partition key | Guarantees ordering of all events for a single application |
| Idempotent producer | Prevents duplicate events when the broker retries on network failures |
| 7-day DLT retention | Gives engineers time to investigate and replay failed messages |
| Non-retryable list in DefaultErrorHandler | Avoids wasting retry budget on structural errors that will always fail |
| Separate `dlqKafkaTemplate` | Generic `Object` value type allows DLQ to forward any payload including partially-deserialised bytes |
