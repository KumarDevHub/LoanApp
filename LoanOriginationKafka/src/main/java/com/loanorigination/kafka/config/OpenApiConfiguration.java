package com.loanorigination.kafka.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfiguration {

    @Value("${server.port:8082}")
    private String serverPort;

    @Bean
    public OpenAPI loanOriginationKafkaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Loan Origination Kafka Service")
                        .description("""
                                Kafka event-publishing service for the Loan Origination platform.

                                Responsibilities:
                                - Accepts loan application events via REST from LoanOriginationAPI
                                - Publishes events to the 'loan-applications' Kafka topic
                                - Routes unprocessable messages to the Dead Letter Topic (loan-applications.DLT)
                                - Audits every DLT message for operational visibility

                                Internal service only — not exposed to the public internet.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Loan Origination Team")
                                .email("KumarDev88m@gmail.com"))
                        .license(new License().name("Private")))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local development"),
                        new Server().url("http://loan-origination-kafka:8082").description("Docker Compose internal")));
    }
}
