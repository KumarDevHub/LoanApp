package com.loanorigination.bff.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Sliding-window rate limiter backed by Redis.
 *
 * Strategy: Redis INCR + EXPIRE per (IP, window) pair.
 *   - Each IP gets a counter key with a TTL equal to the window size.
 *   - If the counter exceeds the configured limit, the request is rejected with 429.
 *
 * Two tiers:
 *   /api/v1/auth/** — stricter limit (default 10 req / 60 s) to protect login/refresh
 *   everything else  — relaxed limit  (default 100 req / 60 s)
 *
 * Fails-open if Redis is unavailable so a cache outage doesn't block all traffic.
 */
@Slf4j
@Component
@Order(-100)
public class RateLimitFilter implements WebFilter {

    private static final String RATE_KEY_PREFIX = "ratelimit::";
    private static final String AUTH_PATH_PREFIX = "/api/v1/auth";

    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    @Value("${rate.limit.auth.requests:10}")
    private int authLimit;

    @Value("${rate.limit.auth.window-seconds:60}")
    private int authWindowSeconds;

    @Value("${rate.limit.api.requests:100}")
    private int apiLimit;

    @Value("${rate.limit.api.window-seconds:60}")
    private int apiWindowSeconds;

    public RateLimitFilter(ReactiveRedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        String ip   = resolveClientIp(exchange);

        boolean isAuthPath = path.startsWith(AUTH_PATH_PREFIX);
        int  limit         = isAuthPath ? authLimit         : apiLimit;
        int  windowSeconds = isAuthPath ? authWindowSeconds : apiWindowSeconds;

        String redisKey = RATE_KEY_PREFIX + ip + "::" + (isAuthPath ? "auth" : "api");

        return redisTemplate.opsForValue()
                .increment(redisKey)
                .flatMap(count -> {
                    if (count == 1) {
                        // First request in window — set TTL
                        return redisTemplate.expire(redisKey, Duration.ofSeconds(windowSeconds))
                                .thenReturn(count);
                    }
                    return Mono.just(count);
                })
                .flatMap(count -> {
                    if (count > limit) {
                        log.warn("Rate limit exceeded: ip={} path={} count={}/{}", ip, path, count, limit);
                        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                        exchange.getResponse().getHeaders().add("Retry-After", String.valueOf(windowSeconds));
                        return exchange.getResponse().setComplete();
                    }
                    return chain.filter(exchange);
                })
                .onErrorResume(e -> {
                    log.error("Rate limit check failed (Redis?): {} — failing open", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    /**
     * Resolves the real client IP, respecting X-Forwarded-For from the AWS ALB.
     */
    private String resolveClientIp(ServerWebExchange exchange) {
        String xff = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        var remoteAddress = exchange.getRequest().getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }
}
