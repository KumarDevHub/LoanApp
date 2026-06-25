package com.loanorigination.bff.service;

import com.loanorigination.bff.dto.LoginRequest;
import com.loanorigination.bff.dto.LoginResponse;
import com.loanorigination.bff.dto.UserInfo;
import com.loanorigination.bff.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * Handles authentication flows: login, token refresh, and logout.
 *
 * NOTE: The login() method is a stub that issues self-signed tokens.
 * In production, replace it with a call to your auth server
 * (Keycloak, AWS Cognito, or a dedicated Auth microservice).
 */
@Slf4j
@Service
public class AuthenticationService {

    private final JwtTokenProvider jwtTokenProvider;
    private final CacheService cacheService;

    public AuthenticationService(JwtTokenProvider jwtTokenProvider, CacheService cacheService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheService = cacheService;
    }

    // -------------------------------------------------------------------------
    // Login
    // -------------------------------------------------------------------------

    public Mono<LoginResponse> login(LoginRequest loginRequest) {
        // TODO: Replace with call to Auth microservice / Keycloak / Cognito.
        // Stub: accepts any credentials and issues a self-signed HS256 token.
        return Mono.fromCallable(() -> {
            String userId = deriveUserId(loginRequest.getEmail());

            Map<String, Object> claims = new HashMap<>();
            claims.put("role", "CUSTOMER");
            claims.put("name", nameFromEmail(loginRequest.getEmail()));

            String accessToken  = jwtTokenProvider.generateAccessToken(userId, loginRequest.getEmail(), claims);
            String refreshToken = jwtTokenProvider.generateRefreshToken(userId, loginRequest.getEmail());

            UserInfo userInfo = UserInfo.builder()
                    .userId(userId)
                    .email(loginRequest.getEmail())
                    .name(nameFromEmail(loginRequest.getEmail()))
                    .role("CUSTOMER")
                    .build();

            log.info("User {} authenticated (stub)", loginRequest.getEmail());

            return LoginResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .expiresIn(3600L)
                    .tokenType("Bearer")
                    .user(userInfo)
                    .build();
        })
        .doOnError(e -> log.error("Login failed for {}: {}", loginRequest.getEmail(), e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Token refresh
    // -------------------------------------------------------------------------

    public Mono<LoginResponse> refreshAccessToken(String refreshToken) {
        return Mono.fromCallable(() -> {
            if (jwtTokenProvider.isExpired(refreshToken)) {
                throw new IllegalArgumentException("Refresh token has expired");
            }

            String userId = jwtTokenProvider.getUserId(refreshToken);

            // Re-issue access token; role preserved as CUSTOMER (stub).
            // In production, look up current role from user store.
            Map<String, Object> claims = new HashMap<>();
            claims.put("role", "CUSTOMER");

            String newAccessToken = jwtTokenProvider.generateAccessToken(userId, userId, claims);

            log.info("Access token refreshed for user: {}", userId);

            return LoginResponse.builder()
                    .accessToken(newAccessToken)
                    .expiresIn(3600L)
                    .tokenType("Bearer")
                    .build();
        })
        .doOnError(e -> log.error("Token refresh failed: {}", e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Logout — blacklist the token's jti in Redis with a TTL matching token life
    // -------------------------------------------------------------------------

    public Mono<Void> logout(String accessToken) {
        return Mono.fromCallable(() -> {
            if (jwtTokenProvider.isExpired(accessToken)) {
                throw new IllegalArgumentException("Token has already expired");
            }
            // Extract both jti and expiry inside a single callable to avoid
            // the "variable used in lambda must be final" scoping problem.
            String jti           = jwtTokenProvider.getJti(accessToken);
            long   expirationMs  = jwtTokenProvider.getExpirationTimeMs(accessToken);
            return new String[]{ jti, String.valueOf(expirationMs) };
        })
        .flatMap(pair -> {
            String jti          = pair[0];
            long   expirationMs = Long.parseLong(pair[1]);
            return cacheService.addToBlacklist(jti, expirationMs);
        })
        .then()
        .doOnSuccess(v  -> log.info("Logout successful — token blacklisted"))
        .doOnError(e    -> log.error("Logout failed: {}", e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String deriveUserId(String email) {
        // In production this comes from the upstream auth service.
        return "user_" + email.split("@")[0] + "_" + System.currentTimeMillis();
    }

    private String nameFromEmail(String email) {
        return email.split("@")[0].replace(".", " ");
    }
}
