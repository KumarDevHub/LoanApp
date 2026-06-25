package com.loanorigination.kafka.producer;

import com.loanorigination.kafka.dto.LoanApplicationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanApplicationProducer {

    private final KafkaTemplate<String, LoanApplicationEvent> kafkaTemplate;

    @Value("${kafka.topic.loan-applications}")
    private String topic;

    /**
     * Publishes a loan application event to the Kafka topic.
     * Uses the applicationId as the message key so that all events for
     * the same application land on the same partition (ordering guarantee).
     */
    public CompletableFuture<SendResult<String, LoanApplicationEvent>> publish(LoanApplicationEvent event) {
        log.info("Publishing event {} for application {} to topic {}",
                event.getEventType(), event.getApplicationId(), topic);

        CompletableFuture<SendResult<String, LoanApplicationEvent>> future =
                kafkaTemplate.send(topic, event.getApplicationId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish application {} to Kafka: {}",
                        event.getApplicationId(), ex.getMessage(), ex);
            } else {
                log.info("Successfully published application {} — partition={}, offset={}",
                        event.getApplicationId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });

        return future;
    }
}
