package com.loanorigination.bff.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfiguration {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI loanBffOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Loan Orchestration BFF API")
                        .description("""
                                Backend-For-Frontend (BFF) layer for the Loan Origination platform.

                                Responsibilities:
                                - Issues and validates HS256 JWT tokens (login / refresh / logout)
                                - Proxies loan application requests to LoanOriginationAPI
                                - Caches responses and blacklists tokens via Redis
                                - Enforces per-IP rate limiting
                                - Exposes a GraphQL endpoint for flexible client queries

                                All protected endpoints require a Bearer token obtained from POST /api/v1/auth/login.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Loan Origination Team")
                                .email("KumarDev88m@gmail.com"))
                        .license(new License().name("Private")))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local development"),
                        new Server().url("http://loan-bff:8080").description("Docker Compose internal")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT access token returned by POST /api/v1/auth/login")));
    }
}
