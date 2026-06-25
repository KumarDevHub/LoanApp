package com.loanorigination.kafka.config;

import com.loanorigination.kafka.dto.LoanApplicationEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.Map;

/**
 * Defines the typed KafkaTemplate used by LoanApplicationProducer.
 *
 * A separate KafkaTemplate<String, Object> is defined in
 * KafkaErrorHandlingConfiguration for the DLQ recoverer — keeping them
 * separate avoids Spring Boot skipping auto-configuration and makes the
 * injection targets unambiguous (Spring matches by generic type).
 */
@Configuration
public class KafkaProducerConfiguration {

    @Bean
    public ProducerFactory<String, LoanApplicationEvent> loanApplicationProducerFactory(
            KafkaProperties kafkaProperties) {
        Map<String, Object> props = kafkaProperties.buildProducerProperties(null);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
        return new DefaultKafkaProducerFactory<>(props);
    }

    /**
     * Typed template injected into LoanApplicationProducer.
     * Spring matches this bean by ResolvableType — KafkaTemplate<String, LoanApplicationEvent>
     * is unambiguous vs the DLQ template KafkaTemplate<String, Object>.
     */
    @Bean
    public KafkaTemplate<String, LoanApplicationEvent> kafkaTemplate(
            ProducerFactory<String, LoanApplicationEvent> loanApplicationProducerFactory) {
        return new KafkaTemplate<>(loanApplicationProducerFactory);
    }
}
