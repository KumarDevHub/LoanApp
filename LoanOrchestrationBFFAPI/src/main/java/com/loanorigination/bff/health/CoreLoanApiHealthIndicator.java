package com.loanorigination.bff.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.ReactiveHealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Reports whether the upstream LoanOriginationAPI (core persistence layer) is reachable.
 * Visible at GET /actuator/health/coreLoanApi.
 *
 * The built-in Redis health indicator is auto-configured by Spring Boot Actuator
 * when spring-boot-starter-data-redis-reactive is on the classpath.
 */
@Component("coreLoanApi")
@Slf4j
public class CoreLoanApiHealthIndicator implements ReactiveHealthIndicator {

    private final WebClient webClient;
    private final String coreLoanApiUrl;

    public CoreLoanApiHealthIndicator(
            WebClient.Builder webClientBuilder,
            @Value("${core.loan.api.url:http://localhost:8081}") String coreLoanApiUrl) {
        this.webClient = webClientBuilder.build();
        this.coreLoanApiUrl = coreLoanApiUrl;
    }

    @Override
    public Mono<Health> health() {
        return webClient.get()
                .uri(coreLoanApiUrl + "/actuator/health")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(3))
                .map(body -> Health.up()
                        .withDetail("url", coreLoanApiUrl)
                        .withDetail("status", "reachable")
                        .build())
                .onErrorResume(ex -> {
                    log.warn("[HealthCheck] CoreLoanApi unreachable at {}: {}", coreLoanApiUrl, ex.getMessage());
                    return Mono.just(Health.down()
                            .withDetail("url", coreLoanApiUrl)
                            .withDetail("error", ex.getMessage())
                            .build());
                });
    }
}
