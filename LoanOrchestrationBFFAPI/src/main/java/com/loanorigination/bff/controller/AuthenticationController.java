package com.loanorigination.bff.controller;

import com.loanorigination.bff.dto.*;
import com.loanorigination.bff.service.AuthenticationService;
import com.loanorigination.bff.service.CacheService;
import com.loanorigination.bff.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
// CORS is handled globally via CorsConfigurationSource in SecurityConfiguration
public class AuthenticationController {

    private final AuthenticationService authenticationService;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheService cacheService;

    public AuthenticationController(AuthenticationService authenticationService, 
                                   JwtTokenProvider jwtTokenProvider,
                                   CacheService cacheService) {
        this.authenticationService = authenticationService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheService = cacheService;
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<ApiResponse<LoginResponse>>> login(@RequestBody LoginRequest loginRequest) {
        log.info("Login request received for email: {}", loginRequest.getEmail());
        
        return authenticationService.login(loginRequest)
                .map(response -> ResponseEntity.ok(ApiResponse.ok(response, "Login successful")))
                .onErrorResume(error -> {
                    log.error("Login failed: {}", error.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(ApiResponse.error("Invalid credentials", "AUTH_001")));
                });
    }

    @PostMapping("/refresh")
    public Mono<ResponseEntity<ApiResponse<LoginResponse>>> refreshToken(
            @RequestBody RefreshTokenRequest request) {
        log.info("Token refresh request received");
        
        return authenticationService.refreshAccessToken(request.getRefreshToken())
                .map(response -> ResponseEntity.ok(ApiResponse.ok(response, "Token refreshed successfully")))
                .onErrorResume(error -> {
                    log.error("Token refresh failed: {}", error.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(ApiResponse.error("Invalid refresh token", "AUTH_002")));
                });
    }

    @PostMapping("/logout")
    public Mono<ResponseEntity<ApiResponse<Object>>> logout(
            @RequestHeader("Authorization") String authHeader) {
        log.info("Logout request received");
        
        String token = extractTokenFromHeader(authHeader);
        if (token == null) {
            return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid authorization header", "AUTH_003")));
        }

        return authenticationService.logout(token)
                .then(Mono.just(ResponseEntity.ok(ApiResponse.ok(null, "Logout successful"))))
                .onErrorResume(error -> {
                    log.error("Logout failed: {}", error.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(ApiResponse.error("Logout failed", "AUTH_004")));
                });
    }

    @GetMapping("/validate")
    public Mono<ResponseEntity<ApiResponse<UserInfo>>> validateToken(
            @RequestHeader("Authorization") String authHeader) {
        log.info("Token validation request received");
        
        String token = extractTokenFromHeader(authHeader);
        if (token == null || jwtTokenProvider.isExpired(token)) {
            return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid or expired token", "AUTH_005")));
        }

        String jti = jwtTokenProvider.getJti(token);
        return cacheService.isTokenBlacklisted(jti)
                .flatMap(isBlacklisted -> {
                    if (isBlacklisted) {
                        return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                .body(ApiResponse.error("Token has been revoked", "AUTH_006")));
                    }

                    String userId = jwtTokenProvider.getUserId(token);
                    UserInfo userInfo = UserInfo.builder()
                            .userId(userId)
                            .email(userId)
                            .role("CUSTOMER")
                            .build();

                    return Mono.just(ResponseEntity.ok(ApiResponse.ok(userInfo, "Token is valid")));
                });
    }

    private String extractTokenFromHeader(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return authHeader.substring(7);
    }
}
