package com.loanorigination.bff.controller;

import com.loanorigination.bff.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthComponent;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Custom health/info endpoints at /api/v1/health/** to avoid clashing with
 * Spring Actuator's built-in /actuator/** handler.
 *
 * Spring Actuator endpoints remain available at /actuator/health, /actuator/info
 * etc. as configured by management.endpoints.web.exposure.include in
 * application.properties.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final HealthEndpoint healthEndpoint;

    public HealthController(HealthEndpoint healthEndpoint) {
        this.healthEndpoint = healthEndpoint;
    }

    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> health() {
        log.debug("Health check requested");

        return Mono.fromCallable(() -> {
            HealthComponent health = healthEndpoint.health();
            Map<String, Object> response = new HashMap<>();
            response.put("status", health.getStatus().toString());
            response.put("timestamp", LocalDateTime.now());
            response.put("service", "LoanOrchestrationBFF");
            response.put("version", "1.0.0");
            return ResponseEntity.ok(response);
        });
    }

    @GetMapping("/ready")
    public Mono<ResponseEntity<Map<String, Object>>> readiness() {
        return Mono.fromCallable(() -> {
            Map<String, Object> response = new HashMap<>();
            response.put("status", "UP");
            response.put("timestamp", LocalDateTime.now());
            response.put("ready", true);
            return ResponseEntity.ok(response);
        });
    }

    @GetMapping("/live")
    public Mono<ResponseEntity<Map<String, Object>>> liveness() {
        return Mono.fromCallable(() -> {
            Map<String, Object> response = new HashMap<>();
            response.put("status", "UP");
            response.put("timestamp", LocalDateTime.now());
            response.put("alive", true);
            return ResponseEntity.ok(response);
        });
    }

    @GetMapping("/info")
    public Mono<ResponseEntity<Map<String, String>>> info() {
        return Mono.fromCallable(() -> {
            Map<String, String> info = new HashMap<>();
            info.put("app.name", "LoanOrchestrationBFF");
            info.put("app.version", "1.0.0");
            info.put("app.description", "BFF for Loan Origination — Spring WebFlux + Redis + GraphQL");
            return ResponseEntity.ok(info);
        });
    }
}
