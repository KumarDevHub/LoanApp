package com.loanorigination.bff.controller;

import com.loanorigination.bff.dto.LoanTermsDTO;
import com.loanorigination.bff.dto.LoanApplicationDTO;
import com.loanorigination.bff.service.CachedLoanTermsService;
import com.loanorigination.bff.service.LoanApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

@Slf4j
@Controller
public class LoanGraphQLController {

    private final CachedLoanTermsService cachedLoanTermsService;
    private final LoanApplicationService loanApplicationService;

    public LoanGraphQLController(CachedLoanTermsService cachedLoanTermsService,
                                 LoanApplicationService loanApplicationService) {
        this.cachedLoanTermsService = cachedLoanTermsService;
        this.loanApplicationService = loanApplicationService;
    }

    // ── Queries ───────────────────────────────────────────────────────────────

    @QueryMapping
    public Mono<LoanTermsDTO> loanTerms(@Argument String tierId) {
        log.info("GraphQL loanTerms tierId={}", tierId);
        return cachedLoanTermsService.getTerms(tierId);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Mono<LoanApplicationDTO> loanApplication(
            @AuthenticationPrincipal Jwt jwt,
            @Argument String applicationId) {

        String userId = jwt.getSubject();
        log.info("GraphQL loanApplication id={} user={}", applicationId, userId);
        return loanApplicationService.getApplication(userId, applicationId);
    }

    // ── Mutations ─────────────────────────────────────────────────────────────

    @MutationMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Mono<LoanApplicationDTO> submitLoanApplication(
            @AuthenticationPrincipal Jwt jwt,
            @Argument String tierId,
            @Argument Double requestedAmount,
            @Argument String purpose) {

        String userId = jwt.getSubject();
        log.info("GraphQL submitLoanApplication user={} tier={} amount={}", userId, tierId, requestedAmount);

        LoanApplicationDTO application = LoanApplicationDTO.builder()
                .tierType(tierId)
                .requestedAmount(requestedAmount)
                .build();

        return loanApplicationService.submitApplication(userId, application);
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<LoanApplicationDTO> approveLoanApplication(@Argument String applicationId) {
        log.info("GraphQL approveLoanApplication id={}", applicationId);
        return loanApplicationService.approveApplication(applicationId);
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<LoanApplicationDTO> rejectLoanApplication(
            @Argument String applicationId,
            @Argument String reason) {
        log.info("GraphQL rejectLoanApplication id={} reason={}", applicationId, reason);
        return loanApplicationService.rejectApplication(applicationId, reason);
    }
}
