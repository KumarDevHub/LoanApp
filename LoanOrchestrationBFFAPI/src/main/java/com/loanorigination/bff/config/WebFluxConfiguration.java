package com.loanorigination.bff.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.http.codec.json.Jackson2JsonDecoder;
import org.springframework.http.codec.json.Jackson2JsonEncoder;
import org.springframework.web.reactive.config.CorsRegistry;
import org.springframework.web.reactive.config.WebFluxConfigurer;

/**
 * WebFlux configuration:
 *  - Global CORS policy (tighten allowed origins before production)
 *  - Jackson codec with JavaTimeModule so LocalDateTime serialises correctly
 *    throughout the reactive pipeline without needing @JsonFormat everywhere
 *
 * NOTE: @EnableWebFlux is intentionally NOT used here because Spring Boot's
 * WebFlux auto-configuration already enables it. Adding @EnableWebFlux on a
 * user config class would disable Boot's auto-config and lose its defaults.
 */
@Configuration
public class WebFluxConfiguration implements WebFluxConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // TODO: replace "*" with your actual front-end origins in production
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Authorization", "X-Request-Id")
                .allowCredentials(false)
                .maxAge(3600);
    }

    @Override
    public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
        configurer.defaultCodecs().jackson2JsonEncoder(
                new Jackson2JsonEncoder(jacksonObjectMapper()));
        configurer.defaultCodecs().jackson2JsonDecoder(
                new Jackson2JsonDecoder(jacksonObjectMapper()));
    }

    @Bean
    public ObjectMapper jacksonObjectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}
