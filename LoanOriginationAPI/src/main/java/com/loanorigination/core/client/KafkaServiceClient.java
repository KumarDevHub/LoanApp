package com.loanorigination.core.client;

import com.loanorigination.core.dto.LoanApplicationDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

@Component
@Slf4j
public class KafkaServiceClient {

    private final RestTemplate restTemplate;
    private final String kafkaServiceUrl;

    public KafkaServiceClient(RestTemplate restTemplate,
                               @Value("${kafka.service.url}") String kafkaServiceUrl) {
        this.restTemplate = restTemplate;
        this.kafkaServiceUrl = kafkaServiceUrl;
    }

    /**
     * Sends the loan application event to the Kafka notification service.
     * Errors are logged but do not propagate — the application has already been
     * persisted; the Kafka publish is a best-effort side effect.
     */
    public void publishLoanApplication(LoanApplicationDTO application) {
        String url = kafkaServiceUrl + "/api/v1/events/loan-application";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<LoanApplicationDTO> request = new HttpEntity<>(application, headers);
            ResponseEntity<Void> response = restTemplate.postForEntity(url, request, Void.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Published loan application {} to Kafka service", application.getApplicationId());
            } else {
                log.warn("Kafka service returned {} for application {}", response.getStatusCode(), application.getApplicationId());
            }
        } catch (Exception e) {
            log.error("Failed to publish loan application {} to Kafka service — continuing without event: {}",
                    application.getApplicationId(), e.getMessage());
        }
    }
}
