package com.loanorigination.core.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Reports whether the downstream LoanOriginationKafka service is reachable.
 * Visible at GET /actuator/health/kafkaService.
 *
 * The built-in DataSource health indicator is auto-configured by Spring Boot Actuator
 * when spring-boot-starter-data-jpa is on the classpath.
 */
@Component("kafkaService")
@RequiredArgsConstructor
@Slf4j
public class KafkaServiceHealthIndicator implements HealthIndicator {

    private final RestTemplate restTemplate;

    @Value("${kafka.service.url:http://localhost:8082}")
    private String kafkaServiceUrl;

    @Override
    public Health health() {
        String url = kafkaServiceUrl + "/actuator/health";
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return Health.up()
                        .withDetail("url", kafkaServiceUrl)
                        .withDetail("status", "reachable")
                        .build();
            }
            return Health.down()
                    .withDetail("url", kafkaServiceUrl)
                    .withDetail("httpStatus", response.getStatusCode().value())
                    .build();
        } catch (Exception ex) {
            log.warn("[HealthCheck] KafkaService unreachable at {}: {}", kafkaServiceUrl, ex.getMessage());
            return Health.down()
                    .withDetail("url", kafkaServiceUrl)
                    .withDetail("error", ex.getMessage())
                    .build();
        }
    }
}
