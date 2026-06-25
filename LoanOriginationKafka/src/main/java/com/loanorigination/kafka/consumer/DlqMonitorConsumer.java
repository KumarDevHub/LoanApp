package com.loanorigination.kafka.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Audit consumer for the Dead Letter Topic (loan-applications.DLT).
 *
 * Every poison-pill message that lands in the DLT is logged here with
 * the full set of diagnostic headers added by DeadLetterPublishingRecoverer:
 *
 *   kafka_dlt-exception-message    - human-readable error description
 *   kafka_dlt-exception-fqcn       - fully-qualified exception class name
 *   kafka_dlt-exception-stacktrace - full stack trace
 *   kafka_dlt-original-topic       - topic the message originally came from
 *   kafka_dlt-original-partition   - original partition
 *   kafka_dlt-original-offset      - original offset
 *   kafka_dlt-original-timestamp   - original message timestamp
 *
 * Production extensions:
 *   - Write DLQ records to a database table for a support/ops dashboard
 *   - Increment a Micrometer counter and alert via Slack / PagerDuty
 *   - Expose a REST endpoint to replay specific DLQ messages after a fix
 */
@Component
@Slf4j
public class DlqMonitorConsumer {

    @KafkaListener(
            topics = "${kafka.topic.loan-applications-dlq}",
            groupId = "${spring.kafka.consumer.group-id}-dlq-monitor"
    )
    public void monitor(ConsumerRecord<String, Object> record, Acknowledgment acknowledgment) {
        String exceptionMessage  = headerValue(record, "kafka_dlt-exception-message");
        String exceptionClass    = headerValue(record, "kafka_dlt-exception-fqcn");
        String originalTopic     = headerValue(record, "kafka_dlt-original-topic");
        String originalPartition = headerValue(record, "kafka_dlt-original-partition");
        String originalOffset    = headerValue(record, "kafka_dlt-original-offset");
        String originalTimestamp = headerValue(record, "kafka_dlt-original-timestamp");

        log.error(
            "[DLQ-MONITOR] Poison-pill detected! " +
            "originalTopic={} partition={} offset={} timestamp={} | " +
            "exception={} | message={} | payload={}",
            originalTopic,
            originalPartition,
            originalOffset,
            originalTimestamp,
            exceptionClass,
            exceptionMessage,
            record.value()
        );

        // TODO: wire Micrometer counter / alert here, e.g.:
        //   meterRegistry.counter("kafka.dlq.messages", "topic", originalTopic).increment();

        // Must acknowledge under MANUAL_IMMEDIATE ack mode or the offset is never committed.
        acknowledgment.acknowledge();
    }

    private String headerValue(ConsumerRecord<?, ?> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        if (header == null) return "n/a";
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
