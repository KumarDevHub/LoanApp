package com.loanorigination.bff.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    // Minimum 32 bytes for HS256
    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes-long!";

    @BeforeEach
    void setup() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret",           SECRET);
        ReflectionTestUtils.setField(provider, "jwtExpirationMs",     3_600_000L);
        ReflectionTestUtils.setField(provider, "refreshTokenExpirationMs", 86_400_000L);
    }

    @Test
    void generateAccessToken_containsSubjectAndClaims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", "CUSTOMER");

        String token = provider.generateAccessToken("user123", "user@example.com", claims);

        assertThat(token).isNotBlank();
        assertThat(provider.getUserId(token)).isEqualTo("user123");
        assertThat(provider.getJti(token)).isNotBlank();
        assertThat(provider.isExpired(token)).isFalse();
    }

    @Test
    void generateRefreshToken_notExpired() {
        String token = provider.generateRefreshToken("user123", "user@example.com");

        assertThat(token).isNotBlank();
        assertThat(provider.getUserId(token)).isEqualTo("user123");
        assertThat(provider.isExpired(token)).isFalse();
    }

    @Test
    void jti_isUniquePerToken() {
        Map<String, Object> claims = new HashMap<>();
        String t1 = provider.generateAccessToken("u1", "a@b.com", claims);
        String t2 = provider.generateAccessToken("u1", "a@b.com", claims);

        assertThat(provider.getJti(t1)).isNotEqualTo(provider.getJti(t2));
    }

    @Test
    void isExpired_malformedToken_returnsTrue() {
        assertThat(provider.isExpired("not.a.jwt")).isTrue();
    }

    @Test
    void expirationTimeMs_isInFuture() {
        Map<String, Object> claims = new HashMap<>();
        String token = provider.generateAccessToken("u1", "a@b.com", claims);
        assertThat(provider.getExpirationTimeMs(token)).isGreaterThan(System.currentTimeMillis());
    }
}
