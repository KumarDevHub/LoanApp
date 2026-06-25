package com.loanorigination.bff.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Issues and introspects self-signed HS256 JWTs.
 *
 * Claim layout:
 *   sub   - userId
 *   email - user email
 *   role  - CUSTOMER | ADMIN | ...
 *   type  - "access" | "refresh"
 *   jti   - UUID; used as the Redis key for token blacklisting on logout
 *   iat / exp - standard timestamps
 */
@Slf4j
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration:3600000}")
    private long jwtExpirationMs;

    @Value("${jwt.refresh-expiration:86400000}")
    private long refreshTokenExpirationMs;

    // -------------------------------------------------------------------------
    // Token generation
    // -------------------------------------------------------------------------

    public String generateAccessToken(String userId, String email, Map<String, Object> extraClaims) {
        Map<String, Object> claims = new HashMap<>(extraClaims);
        claims.put("email", email);
        claims.put("type", "access");
        return buildToken(userId, claims, jwtExpirationMs);
    }

    public String generateRefreshToken(String userId, String email) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("email", email);
        claims.put("type", "refresh");
        return buildToken(userId, claims, refreshTokenExpirationMs);
    }

    private String buildToken(String subject, Map<String, Object> claims, long expirationMs) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .id(UUID.randomUUID().toString())   // jti — blacklist handle
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(signingKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    // -------------------------------------------------------------------------
    // Token introspection
    // -------------------------------------------------------------------------

    /** Returns the 'sub' claim (userId). */
    public String getUserId(String token) {
        return parseClaims(token).getSubject();
    }

    /** Returns the 'jti' claim used as the Redis blacklist key. */
    public String getJti(String token) {
        return parseClaims(token).getId();
    }

    /** Returns epoch-millis when the token expires. */
    public long getExpirationTimeMs(String token) {
        return parseClaims(token).getExpiration().getTime();
    }

    /**
     * Returns true when the token cannot be parsed or is past its expiry.
     * Does NOT check the Redis blacklist — BlacklistTokenWebFilter handles that.
     */
    public boolean isExpired(String token) {
        try {
            return parseClaims(token).getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("JWT validation error: {}", e.getMessage());
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }
}

