package com.loanorigination.bff.service;

import com.loanorigination.bff.client.CoreLoanClient;
import com.loanorigination.bff.dto.LoanApplicationDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoanApplicationServiceTest {

    @Mock
    private CoreLoanClient coreLoanClient;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private LoanApplicationService loanApplicationService;

    // ── Submit ────────────────────────────────────────────────────────────────

    @Test
    void submitApplication_enrichesDtoAndCallsCore() {
        LoanApplicationDTO incoming = LoanApplicationDTO.builder()
                .tierType("TIER_A")
                .requestedAmount(50000.0)
                .build();

        LoanApplicationDTO saved = LoanApplicationDTO.builder()
                .applicationId("APP-001")
                .userId("user_42")
                .tierType("TIER_A")
                .requestedAmount(50000.0)
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();

        when(coreLoanClient.submitLoanApplication(eq("user_42"), any())).thenReturn(Mono.just(saved));

        StepVerifier.create(loanApplicationService.submitApplication("user_42", incoming))
                .assertNext(result -> {
                    assertThat(result.getApplicationId()).isEqualTo("APP-001");
                    assertThat(result.getStatus()).isEqualTo("PENDING");
                })
                .verifyComplete();

        // Verify userId and status were set before the downstream call
        assertThat(incoming.getUserId()).isEqualTo("user_42");
        assertThat(incoming.getStatus()).isEqualTo("PENDING");
    }

    // ── Get (cache hit) ───────────────────────────────────────────────────────

    @Test
    void getApplication_cacheHit_doesNotCallCore() {
        LoanApplicationDTO cached = LoanApplicationDTO.builder()
                .applicationId("APP-002")
                .status("APPROVED")
                .build();

        when(cacheService.get(eq("loan:app::APP-002"), eq(LoanApplicationDTO.class)))
                .thenReturn(Mono.just(cached));

        StepVerifier.create(loanApplicationService.getApplication("user_42", "APP-002"))
                .assertNext(r -> assertThat(r.getStatus()).isEqualTo("APPROVED"))
                .verifyComplete();

        verifyNoInteractions(coreLoanClient);
    }

    // ── Get (cache miss) ──────────────────────────────────────────────────────

    @Test
    void getApplication_cacheMiss_callsCoreAndPopulatesCache() {
        LoanApplicationDTO fromCore = LoanApplicationDTO.builder()
                .applicationId("APP-003")
                .status("PENDING")
                .build();

        when(cacheService.get(eq("loan:app::APP-003"), eq(LoanApplicationDTO.class)))
                .thenReturn(Mono.empty());
        when(coreLoanClient.getLoanApplication("user_42", "APP-003"))
                .thenReturn(Mono.just(fromCore));
        when(cacheService.set(eq("loan:app::APP-003"), eq(fromCore), any()))
                .thenReturn(Mono.empty());

        StepVerifier.create(loanApplicationService.getApplication("user_42", "APP-003"))
                .assertNext(r -> assertThat(r.getApplicationId()).isEqualTo("APP-003"))
                .verifyComplete();

        verify(cacheService).set(eq("loan:app::APP-003"), eq(fromCore), any());
    }

    // ── Approve ───────────────────────────────────────────────────────────────

    @Test
    void approveApplication_invalidatesCacheAfterCoreCall() {
        LoanApplicationDTO approved = LoanApplicationDTO.builder()
                .applicationId("APP-004")
                .status("APPROVED")
                .build();

        when(coreLoanClient.approveLoanApplication("APP-004")).thenReturn(Mono.just(approved));
        when(cacheService.delete("loan:app::APP-004")).thenReturn(Mono.just(1L));

        StepVerifier.create(loanApplicationService.approveApplication("APP-004"))
                .assertNext(r -> assertThat(r.getStatus()).isEqualTo("APPROVED"))
                .verifyComplete();

        verify(cacheService).delete("loan:app::APP-004");
    }
}
