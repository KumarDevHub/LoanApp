package com.loanorigination.kafka.consumer;

import com.loanorigination.kafka.dto.LoanApplicationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumes loan application events from the main topic.
 *
 * Error handling strategy (managed by KafkaErrorHandlingConfiguration):
 *
 *   - Deserialization failure  -> non-retryable -> DLT immediately
 *   - IllegalArgumentException -> non-retryable -> DLT immediately
 *   - Any other RuntimeException -> retried up to 3 times (1s/2s/4s back-off)
 *                                   -> DLT after all retries exhausted
 *
 * The consumer does NOT catch exceptions itself for routing purposes;
 * it lets them propagate so the DefaultErrorHandler can apply the
 * correct retry / DLQ policy.  Only truly expected, handled conditions
 * (like a skippable warning) are caught locally.
 */
@Component
@Slf4j
public class LoanApplicationConsumer {

    @KafkaListener(
            topics = "${kafka.topic.loan-applications}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(
            @Payload LoanApplicationEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset,
            Acknowledgment acknowledgment) {

        log.info("[Consumer] Received event | type={} applicationId={} userId={} status={} " +
                        "topic={} partition={} offset={}",
                event.getEventType(),
                event.getApplicationId(),
                event.getUserId(),
                event.getStatus(),
                topic, partition, offset);

        // Validate the payload -- an invalid/incomplete event is a poison pill.
        // Throwing IllegalArgumentException here triggers the non-retryable path
        // in DefaultErrorHandler, so the message goes straight to the DLT without
        // burning retry budget.
        validateEvent(event);

        // Process the event (extend this with real business logic).
        processEvent(event);

        // Manually acknowledge only after successful processing.
        acknowledgment.acknowledge();

        log.info("[Consumer] Successfully processed application {} | offset committed",
                event.getApplicationId());
    }

    // -- Private helpers -------------------------------------------------------

    /**
     * Validates required fields on the incoming event.
     * Throws IllegalArgumentException for any structural problem so the
     * error handler routes it to the DLT without retrying.
     */
    private void validateEvent(LoanApplicationEvent event) {
        if (event.getApplicationId() == null || event.getApplicationId().isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid loan application event: applicationId is missing");
        }
        if (event.getUserId() == null || event.getUserId().isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid loan application event: userId is missing for application "
                            + event.getApplicationId());
        }
        if (event.getRequestedAmount() == null || event.getRequestedAmount() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid loan application event: requestedAmount must be > 0 for application "
                            + event.getApplicationId());
        }
        if (event.getTierType() == null || event.getTierType().isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid loan application event: tierType is missing for application "
                            + event.getApplicationId());
        }
    }

    /**
     * Core processing logic.  Any RuntimeException thrown here is retryable
     * (e.g. a downstream HTTP call that timed out) unless it is listed in
     * DefaultErrorHandler.addNotRetryableExceptions().
     */
    private void processEvent(LoanApplicationEvent event) {
        // TODO: extend with real downstream integrations, e.g.:
        //   - Persist to event-log table
        //   - Trigger credit-check workflow
        //   - Send confirmation notification
        log.debug("[Consumer] Processing application {} | amount={} tier={}",
                event.getApplicationId(),
                event.getRequestedAmount(),
                event.getTierType());
    }
}
