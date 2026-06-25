package com.loanorigination.bff.filter;

import com.loanorigination.bff.service.CacheService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;

/**
 * Reactive WebFilter that enforces the JWT blacklist.
 *
 * When a user logs out, their JWT's 'jti' claim is stored in Redis with a TTL
 * matching the token's remaining lifespan.  This filter intercepts every
 * authenticated request BEFORE Spring Security validates the signature:
 *
 *   1. Extract the Bearer token from the Authorization header.
 *   2. Decode the JWT (no signature verification here — Spring Security does that).
 *   3. Read the 'jti' claim.
 *   4. If that jti is in the Redis blacklist, reject with 401 immediately.
 *   5. Otherwise continue the filter chain.
 *
 * Public routes (auth/**, health, graphiql) skip the blacklist check since
 * they carry no Bearer token.
 *
 * Order is set low so this runs before Spring Security's own filters.
 */
@Slf4j
@Component
@Order(-200)
public class BlacklistTokenWebFilter implements WebFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final CacheService cacheService;
    private final String jwtSecret;

    public BlacklistTokenWebFilter(CacheService cacheService,
                                   @Value("${jwt.secret}") String jwtSecret) {
        this.cacheService = cacheService;
        this.jwtSecret    = jwtSecret;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String authHeader = exchange.getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        // No Bearer token — let the chain handle it (e.g. public routes)
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return chain.filter(exchange);
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        String jti   = extractJti(token);

        if (jti == null) {
            // Malformed / unsigned token — Spring Security will reject it later
            return chain.filter(exchange);
        }

        return cacheService.isTokenBlacklisted(jti)
                .flatMap(blacklisted -> {
                    if (Boolean.TRUE.equals(blacklisted)) {
                        log.warn("Rejected blacklisted token jti={} on path={}",
                                jti, exchange.getRequest().getPath());
                        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                        return exchange.getResponse().setComplete();
                    }
                    return chain.filter(exchange);
                })
                .onErrorResume(e -> {
                    // Redis unavailable — fail-open to avoid disrupting all traffic.
                    // Change to fail-closed (return 503) if your policy requires it.
                    log.error("Blacklist check failed (Redis?): {} — failing open", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    /**
     * Parses the JWT payload WITHOUT verifying the signature to extract jti.
     * Signature verification happens downstream in Spring Security.
     * Returns null if the token cannot be parsed at all.
     */
    private String extractJti(String token) {
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return claims.getId();
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Could not extract jti from token: {}", e.getMessage());
            return null;
        }
    }
}
