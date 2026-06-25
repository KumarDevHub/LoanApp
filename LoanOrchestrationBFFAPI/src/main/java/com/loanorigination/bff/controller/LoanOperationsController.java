package com.loanorigination.bff.controller;

import com.loanorigination.bff.dto.*;
import com.loanorigination.bff.service.CachedLoanTermsService;
import com.loanorigination.bff.service.LoanApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/loans")
public class LoanOperationsController {

    private final CachedLoanTermsService    cachedLoanTermsService;
    private final LoanApplicationService    loanApplicationService;

    public LoanOperationsController(CachedLoanTermsService cachedLoanTermsService,
                                    LoanApplicationService loanApplicationService) {
        this.cachedLoanTermsService = cachedLoanTermsService;
        this.loanApplicationService = loanApplicationService;
    }

    // -------------------------------------------------------------------------
    // Loan Terms (public — cached in Redis, no auth required)
    // -------------------------------------------------------------------------

    @GetMapping("/terms/{tierId}")
    public Mono<ResponseEntity<ApiResponse<LoanTermsDTO>>> getLoanTerms(@PathVariable String tierId) {
        log.info("GET /terms/{}", tierId);
        return cachedLoanTermsService.getTerms(tierId)
                .map(terms -> ResponseEntity.ok(ApiResponse.ok(terms, "Loan terms retrieved")))
                .onErrorResume(e -> {
                    log.error("getLoanTerms failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(ApiResponse.error("Loan terms not found", "LOAN_001")));
                });
    }

    // -------------------------------------------------------------------------
    // Loan Applications
    // -------------------------------------------------------------------------

    @GetMapping("/applications")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Mono<ResponseEntity<ApiResponse<List<LoanApplicationDTO>>>> listLoanApplications(
            @AuthenticationPrincipal Jwt jwt) {

        String userId = jwt.getSubject();
        log.info("GET /applications user={}", userId);

        return loanApplicationService.listApplications(userId)
                .collectList()
                .map(list -> ResponseEntity.ok(ApiResponse.ok(list, "Loan applications retrieved")))
                .onErrorResume(e -> {
                    log.error("listLoanApplications failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(ApiResponse.error("Failed to retrieve loan applications", "LOAN_006")));
                });
    }

    @PostMapping("/applications")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Mono<ResponseEntity<ApiResponse<LoanApplicationDTO>>> submitLoanApplication(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody LoanApplicationDTO application) {

        String userId = jwt.getSubject();
        log.info("POST /applications user={}", userId);

        return loanApplicationService.submitApplication(userId, application)
                .map(r -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.ok(r, "Loan application submitted")))
                .onErrorResume(e -> {
                    log.error("submitLoanApplication failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(ApiResponse.error("Failed to submit loan application", "LOAN_002")));
                });
    }

    @GetMapping("/applications/{applicationId}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public Mono<ResponseEntity<ApiResponse<LoanApplicationDTO>>> getLoanApplication(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationId) {

        String userId = jwt.getSubject();
        log.info("GET /applications/{} user={}", applicationId, userId);

        return loanApplicationService.getApplication(userId, applicationId)
                .map(app -> ResponseEntity.ok(ApiResponse.ok(app, "Loan application retrieved")))
                .onErrorResume(e -> {
                    log.error("getLoanApplication failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(ApiResponse.error("Loan application not found", "LOAN_003")));
                });
    }

    @PutMapping("/applications/{applicationId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<ResponseEntity<ApiResponse<LoanApplicationDTO>>> approveLoanApplication(
            @PathVariable String applicationId) {

        log.info("PUT /applications/{}/approve", applicationId);
        return loanApplicationService.approveApplication(applicationId)
                .map(r -> ResponseEntity.ok(ApiResponse.ok(r, "Loan application approved")))
                .onErrorResume(e -> {
                    log.error("approveLoanApplication failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(ApiResponse.error("Failed to approve loan application", "LOAN_004")));
                });
    }

    @PutMapping("/applications/{applicationId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public Mono<ResponseEntity<ApiResponse<LoanApplicationDTO>>> rejectLoanApplication(
            @PathVariable String applicationId,
            @RequestParam String reason) {

        log.info("PUT /applications/{}/reject reason={}", applicationId, reason);
        return loanApplicationService.rejectApplication(applicationId, reason)
                .map(r -> ResponseEntity.ok(ApiResponse.ok(r, "Loan application rejected")))
                .onErrorResume(e -> {
                    log.error("rejectLoanApplication failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(ApiResponse.error("Failed to reject loan application", "LOAN_005")));
                });
    }
}
