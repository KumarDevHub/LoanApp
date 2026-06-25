package com.loanorigination.bff.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CacheServiceTest {

    @Mock
    private ReactiveRedisTemplate<String, Object> redisTemplate;

    @Mock
    private ReactiveValueOperations<String, Object> valueOps;

    @InjectMocks
    private CacheService cacheService;

    @Test
    void addToBlacklist_setsKeyWithTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.set(
                eq("blacklist::test-jti"),
                eq(Boolean.TRUE),
                any(Duration.class)))
                .thenReturn(Mono.just(Boolean.TRUE));

        long futureExpiry = System.currentTimeMillis() + 3_600_000L;

        StepVerifier.create(cacheService.addToBlacklist("test-jti", futureExpiry))
                .expectNext(Boolean.TRUE)
                .verifyComplete();
    }

    @Test
    void isTokenBlacklisted_existingKey_returnsTrue() {
        when(redisTemplate.hasKey("blacklist::test-jti")).thenReturn(Mono.just(true));

        StepVerifier.create(cacheService.isTokenBlacklisted("test-jti"))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void isTokenBlacklisted_missingKey_returnsFalse() {
        when(redisTemplate.hasKey("blacklist::ghost-jti")).thenReturn(Mono.just(false));

        StepVerifier.create(cacheService.isTokenBlacklisted("ghost-jti"))
                .expectNext(false)
                .verifyComplete();
    }
}
