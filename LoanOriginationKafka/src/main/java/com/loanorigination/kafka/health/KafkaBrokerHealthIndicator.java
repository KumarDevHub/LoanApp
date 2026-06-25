package com.loanorigination.kafka.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.DescribeClusterResult;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Verifies Kafka broker connectivity by performing a lightweight cluster describe.
 * Visible at GET /actuator/health/kafkaBroker.
 *
 * Spring Boot Actuator also exposes a built-in 'kafka' indicator that checks
 * the KafkaTemplate; this indicator adds broker-level cluster metadata.
 */
@Component("kafkaBroker")
@RequiredArgsConstructor
@Slf4j
public class KafkaBrokerHealthIndicator implements HealthIndicator {

    private final KafkaAdmin kafkaAdmin;

    @Override
    public Health health() {
        try (AdminClient adminClient = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            DescribeClusterResult cluster = adminClient.describeCluster();
            String clusterId = cluster.clusterId().get(3, TimeUnit.SECONDS);
            int nodeCount = cluster.nodes().get(3, TimeUnit.SECONDS).size();

            return Health.up()
                    .withDetail("clusterId", clusterId)
                    .withDetail("brokerCount", nodeCount)
                    .build();
        } catch (Exception ex) {
            log.warn("[HealthCheck] Kafka broker unreachable: {}", ex.getMessage());
            return Health.down()
                    .withDetail("error", ex.getMessage())
                    .build();
        }
    }
}
