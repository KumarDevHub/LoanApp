package com.loanorigination.bff.service;

import com.loanorigination.bff.dto.LoginRequest;
import com.loanorigination.bff.dto.LoginResponse;
import com.loanorigination.bff.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private AuthenticationService authenticationService;

    // Stubs are declared per-test to avoid UnnecessaryStubbingException
    // on tests that do not call token generation methods.

    @Test
    void login_returnsTokensAndUserInfo() {
        when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), anyMap()))
                .thenReturn("mock-access-token");
        when(jwtTokenProvider.generateRefreshToken(anyString(), anyString()))
                .thenReturn("mock-refresh-token");

        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("secret")
                .build();

        StepVerifier.create(authenticationService.login(request))
                .assertNext(response -> {
                    assertThat(response.getAccessToken()).isEqualTo("mock-access-token");
                    assertThat(response.getRefreshToken()).isEqualTo("mock-refresh-token");
                    assertThat(response.getTokenType()).isEqualTo("Bearer");
                    assertThat(response.getExpiresIn()).isEqualTo(3600L);
                    assertThat(response.getUser()).isNotNull();
                    assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
                })
                .verifyComplete();
    }

    @Test
    void logout_blacklistsToken() {
        String token = "some.jwt.token";
        String jti   = "abc-uuid-123";

        when(jwtTokenProvider.isExpired(token)).thenReturn(false);
        when(jwtTokenProvider.getJti(token)).thenReturn(jti);
        when(jwtTokenProvider.getExpirationTimeMs(token))
                .thenReturn(System.currentTimeMillis() + 3_600_000L);
        when(cacheService.addToBlacklist(eq(jti), anyLong()))
                .thenReturn(Mono.just(Boolean.TRUE));

        StepVerifier.create(authenticationService.logout(token))
                .verifyComplete();
    }

    @Test
    void logout_expiredToken_returnsError() {
        String token = "expired.jwt.token";
        when(jwtTokenProvider.isExpired(token)).thenReturn(true);

        StepVerifier.create(authenticationService.logout(token))
                .expectErrorMatches(e ->
                        e instanceof IllegalArgumentException &&
                        e.getMessage().contains("expired"))
                .verify();
    }

    @Test
    void refreshAccessToken_expiredToken_returnsError() {
        String refreshToken = "expired.refresh.token";
        when(jwtTokenProvider.isExpired(refreshToken)).thenReturn(true);

        StepVerifier.create(authenticationService.refreshAccessToken(refreshToken))
                .expectErrorMatches(e ->
                        e instanceof IllegalArgumentException &&
                        e.getMessage().contains("expired"))
                .verify();
    }

    @Test
    void refreshAccessToken_validToken_returnsNewAccessToken() {
        String refreshToken = "valid.refresh.token";
        when(jwtTokenProvider.isExpired(refreshToken)).thenReturn(false);
        when(jwtTokenProvider.getUserId(refreshToken)).thenReturn("user_123");
        when(jwtTokenProvider.generateAccessToken(eq("user_123"), eq("user_123"), anyMap()))
                .thenReturn("new-access-token");

        StepVerifier.create(authenticationService.refreshAccessToken(refreshToken))
                .assertNext(response -> {
                    assertThat(response.getAccessToken()).isEqualTo("new-access-token");
                    assertThat(response.getTokenType()).isEqualTo("Bearer");
                })
                .verifyComplete();
    }
}
