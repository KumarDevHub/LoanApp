package com.loanorigination.bff.config;

import com.loanorigination.bff.security.JwtAuthenticationConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import javax.crypto.spec.SecretKeySpec;
import java.util.List;

/**
 * WebFlux Security configuration.
 *
 * JWT validation uses a custom NimbusReactiveJwtDecoder backed by our HS256
 * secret key.  This avoids the issuer-uri OIDC discovery endpoint that the
 * Spring auto-config would otherwise try to contact at startup.
 *
 * @EnableReactiveMethodSecurity is required to honour @PreAuthorize on
 * reactive controller methods.
 */
@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity
public class SecurityConfiguration {

    private static final String[] PUBLIC_PATHS = {
        // Auth endpoints — no token required
        "/api/v1/auth/**",
        // GraphQL
        "/graphql",
        "/graphql-ws",
        "/graphiql",
        // Actuator
        "/actuator/health",
        "/actuator/health/**",
        "/actuator/info",
        // Swagger UI + OpenAPI spec (springdoc)
        "/swagger-ui.html",
        "/swagger-ui/**",
        "/api-docs",
        "/api-docs/**",
        "/webjars/**"
    };

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(
            ServerHttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter) {
        return http
            // CORS must be enabled here so Spring Security hands off preflight
            // OPTIONS requests to the CorsConfigurationSource bean rather than
            // blocking them before they reach the WebFlux handler.
            .cors(Customizer.withDefaults())
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers(PUBLIC_PATHS).permitAll()
                .anyExchange().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
            )
            .build();
    }

    /**
     * CORS policy consumed by Spring Security's cors() customizer.
     *
     * WebFluxConfigurer.addCorsMappings() is NOT consulted by Spring Security —
     * the security filter chain runs before WebFlux's handler mapping, so
     * preflight OPTIONS requests never reach the WebFlux CORS handler unless
     * Security is explicitly told about allowed origins here.
     *
     * TODO: replace "*" with your real front-end origin(s) before production.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Authorization", "X-Request-Id"));
        // allowCredentials must be false when allowedOriginPatterns contains "*"
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /**
     * Provides a HS256 ReactiveJwtDecoder using the shared secret.
     * Spring Security will call this for every inbound Bearer token instead of
     * trying to reach an OIDC discovery endpoint.
     */
    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder(@Value("${jwt.secret}") String secret) {
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(), "HmacSHA256");
        return NimbusReactiveJwtDecoder
                .withSecretKey(secretKeySpec)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256)
                .build();
    }
}

