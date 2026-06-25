package com.loanorigination.core.config;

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

    @Value("${server.port:8081}")
    private String serverPort;

    @Bean
    public OpenAPI loanOriginationApiOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Loan Origination API")
                        .description("""
                                Core persistence service for the Loan Origination platform.

                                Responsibilities:
                                - Persists loan applications to PostgreSQL (H2 in local/dev)
                                - Provides CRUD + status-transition endpoints for loan applications
                                - Publishes application events to LoanOriginationKafka after each save
                                - Called exclusively by the BFF; not exposed to the public internet

                                No authentication is required (internal service — protected by network policy).
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Loan Origination Team")
                                .email("KumarDev88m@gmail.com"))
                        .license(new License().name("Private")))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local development"),
                        new Server().url("http://loan-origination-api:8081").description("Docker Compose internal")));
    }
}
