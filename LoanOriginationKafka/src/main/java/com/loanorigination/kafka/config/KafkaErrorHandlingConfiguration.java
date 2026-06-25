package com.loanorigination.kafka.config;

import com.fasterxml.jackson.core.JsonParseException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.messaging.converter.MessageConversionException;

import java.util.Map;

/**
 * Kafka error-handling configuration for LoanOriginationKafka.
 *
 * Strategy:
 *   1. Transient errors (e.g. temporary downstream failures) are retried
 *      up to 3 times with exponential back-off (1s -> 2s -> 4s).
 *   2. Non-retryable errors (bad JSON, schema mismatch, validation failures)
 *      are immediately routed to the Dead Letter Topic (DLT) without retrying.
 *   3. Messages that exhaust all retries are also routed to the DLT.
 *
 * The DeadLetterPublishingRecoverer automatically enriches each DLT message
 * with diagnostic headers:
 *   - kafka_dlt-exception-message   : human-readable error message
 *   - kafka_dlt-exception-fqcn      : fully-qualified exception class name
 *   - kafka_dlt-exception-stacktrace: full stack trace
 *   - kafka_dlt-original-topic      : source topic
 *   - kafka_dlt-original-partition  : source partition
 *   - kafka_dlt-original-offset     : source offset
 *   - kafka_dlt-original-timestamp  : source message timestamp
 */
@Configuration
@Slf4j
public class KafkaErrorHandlingConfiguration {

    @Value("${kafka.topic.loan-applications-dlq}")
    private String dlqTopicName;

    // -- DLQ producer ---------------------------------------------------------

    /**
     * A dedicated ProducerFactory<String, Object> for DLQ publishing.
     * Uses a generic JsonSerializer so it can forward any payload
     * (including already-serialised bytes from failed deserialisations).
     */
    @Bean
    public ProducerFactory<String, Object> dlqProducerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = kafkaProperties.buildProducerProperties(null);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaProducerFactory<>(props);
    }

    /**
     * KafkaTemplate used exclusively by the DeadLetterPublishingRecoverer.
     * Kept separate from the typed template used by LoanApplicationProducer.
     */
    @Bean
    public KafkaTemplate<String, Object> dlqKafkaTemplate(
            ProducerFactory<String, Object> dlqProducerFactory) {
        return new KafkaTemplate<>(dlqProducerFactory);
    }

    // -- Dead Letter Publishing Recoverer --------------------------------------

    /**
     * Routes failed messages to loan-applications.DLT preserving the original
     * partition so message order within a partition can be reconstructed.
     *
     * Partition = -1 delegates to the Kafka partitioner when the DLT has a
     * different partition count; use record.partition() when counts match.
     */
    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            KafkaTemplate<String, Object> dlqKafkaTemplate) {

        return new DeadLetterPublishingRecoverer(
                dlqKafkaTemplate,
                (record, ex) -> {
                    log.error(
                        "[DLQ] Routing failed message to {} | topic={} partition={} offset={} | error={}",
                        dlqTopicName,
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        ex.getMessage()
                    );
                    return new TopicPartition(dlqTopicName, record.partition());
                }
        );
    }

    // -- Default Error Handler -------------------------------------------------

    /**
     * Wires the retry policy and DLQ recoverer into Spring Kafka's listener
     * container.  Spring Boot auto-detects a DefaultErrorHandler bean and
     * applies it to every @KafkaListener container automatically.
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            DeadLetterPublishingRecoverer deadLetterPublishingRecoverer) {

        // Exponential back-off: 3 retries, 1s -> 2s -> 4s (max 10s cap)
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
        backOff.setInitialInterval(1_000L);
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(10_000L);

        DefaultErrorHandler handler = new DefaultErrorHandler(deadLetterPublishingRecoverer, backOff);

        // -- Non-retryable exceptions ------------------------------------------
        // These indicate a fundamentally bad message (poison pill).
        // Skip all retries and send straight to the DLT.
        handler.addNotRetryableExceptions(
                // Deserialization / format errors
                JsonParseException.class,
                DeserializationException.class,
                MessageConversionException.class,
                // Java type / class errors
                ClassCastException.class,
                // Application-level validation of the payload
                IllegalArgumentException.class
        );

        // Log when a record is being retried
        handler.setRetryListeners((record, ex, deliveryAttempt) ->
            log.warn("[Retry {}/3] topic={} partition={} offset={} | {}",
                    deliveryAttempt,
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    ex.getMessage())
        );

        return handler;
    }
}
