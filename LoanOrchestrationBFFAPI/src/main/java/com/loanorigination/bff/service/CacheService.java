package com.loanorigination.bff.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Service
public class CacheService {

    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    public CacheService(ReactiveRedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public <T> Mono<Void> set(String key, T value, Duration ttl) {
        return redisTemplate.opsForValue()
                .set(key, value, ttl)
                .doOnSuccess(result -> log.debug("Cached key: {} with TTL: {}", key, ttl))
                .doOnError(error -> log.error("Error caching key: {}", key, error))
                .then();
    }

    public <T> Mono<T> get(String key, Class<T> type) {
        return redisTemplate.opsForValue()
                .get(key)
                .cast(type)
                .doOnNext(value -> log.debug("Retrieved from cache: {}", key))
                .switchIfEmpty(Mono.defer(() -> {
                    log.debug("Cache miss for key: {}", key);
                    return Mono.empty();
                }));
    }

    public Mono<Boolean> hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    public Mono<Long> delete(String key) {
        return redisTemplate.delete(key)
                .doOnSuccess(count -> log.debug("Deleted {} keys", count));
    }

    public Mono<Boolean> addToBlacklist(String tokenId, long expirationTimeMs) {
        String blacklistKey = "blacklist::" + tokenId;
        final long ttlSeconds = Math.max(1, (expirationTimeMs - System.currentTimeMillis()) / 1000);

        return redisTemplate.opsForValue()
                .set(blacklistKey, true, Duration.ofSeconds(ttlSeconds))
                .doOnSuccess(result -> log.info("Added token to blacklist: {} with TTL: {}s", tokenId, ttlSeconds))
                .map(result -> result != null);
    }

    public Mono<Boolean> isTokenBlacklisted(String tokenId) {
        String blacklistKey = "blacklist::" + tokenId;
        return redisTemplate.hasKey(blacklistKey)
                .doOnNext(isBlacklisted -> {
                    if (isBlacklisted) {
                        log.warn("Token found in blacklist: {}", tokenId);
                    }
                });
    }

    public Mono<Void> setSession(String sessionId, String userId, Duration ttl) {
        String sessionKey = "session::" + sessionId;
        return redisTemplate.opsForValue()
                .set(sessionKey, userId, ttl)
                .doOnSuccess(result -> log.debug("Session created: {} for user: {}", sessionId, userId))
                .then();
    }

    public Mono<String> getSession(String sessionId) {
        String sessionKey = "session::" + sessionId;
        return redisTemplate.opsForValue()
                .get(sessionKey)
                .cast(String.class)
                .switchIfEmpty(Mono.defer(() -> {
                    log.debug("Session not found or expired: {}", sessionId);
                    return Mono.empty();
                }));
    }

    public Mono<Long> deleteSession(String sessionId) {
        String sessionKey = "session::" + sessionId;
        return redisTemplate.delete(sessionKey);
    }
}
