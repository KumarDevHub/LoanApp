package com.loanorigination.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfiguration {

    @Value("${kafka.topic.loan-applications}")
    private String loanApplicationsTopic;

    @Value("${kafka.topic.loan-applications-dlq}")
    private String loanApplicationsDlqTopic;

    /**
     * Main processing topic.
     * Partitions=3 gives basic parallelism; replication-factor=1 is
     * fine for single-broker local/dev use. Adjust for production.
     */
    @Bean
    public NewTopic loanApplicationsTopic() {
        return TopicBuilder.name(loanApplicationsTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    /**
     * Dead Letter Topic (DLT) for loan-applications.
     *
     * Messages land here when:
     *   - Deserialization fails (malformed JSON / wrong schema)
     *   - Processing throws a non-retryable exception
     *   - All retry attempts are exhausted for a retryable exception
     *
     * Retention is set to 7 days (vs. the default 1 day on the main topic)
     * so engineers have time to inspect and replay failed messages.
     * Use the same partition count as the main topic so the DLQ recoverer
     * can preserve the original partition affinity.
     */
    @Bean
    public NewTopic loanApplicationsDlqTopic() {
        return TopicBuilder.name(loanApplicationsDlqTopic)
                .partitions(3)
                .replicas(1)
                // 7-day retention in milliseconds
                .config("retention.ms", String.valueOf(7 * 24 * 60 * 60 * 1000L))
                .build();
    }
}
