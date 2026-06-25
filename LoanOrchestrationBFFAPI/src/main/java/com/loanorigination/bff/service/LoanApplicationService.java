package com.loanorigination.bff.service;

import com.loanorigination.bff.client.CoreLoanClient;
import com.loanorigination.bff.dto.LoanApplicationDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Orchestration service for loan application operations.
 *
 * Sits between the controllers and CoreLoanClient, handling:
 *  - Application caching (GET by ID cached for 5 minutes)
 *  - Cache invalidation on status changes (approve / reject)
 *  - Common enrichment / validation before forwarding to core
 *  - Separation of orchestration logic from controller thin-wrappers
 */
@Slf4j
@Service
public class LoanApplicationService {

    private static final Duration APPLICATION_CACHE_TTL = Duration.ofMinutes(5);
    private static final String   APP_CACHE_KEY_PREFIX  = "loan:app::";

    private final CoreLoanClient coreLoanClient;
    private final CacheService   cacheService;

    public LoanApplicationService(CoreLoanClient coreLoanClient, CacheService cacheService) {
        this.coreLoanClient = coreLoanClient;
        this.cacheService   = cacheService;
    }

    // -------------------------------------------------------------------------
    // List
    // -------------------------------------------------------------------------

    /**
     * Returns all loan applications belonging to the given user.
     * Delegates directly to the core API with no caching (list results change frequently).
     */
    public Flux<LoanApplicationDTO> listApplications(String userId) {
        log.info("Listing applications for user={}", userId);
        return coreLoanClient.getUserApplications(userId)
                .doOnError(e -> log.error("List failed for user={}: {}", userId, e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Submit
    // -------------------------------------------------------------------------

    /**
     * Enriches the incoming DTO with server-side defaults, then forwards it to
     * the Core Loan API.  The submitted application is NOT cached because it
     * starts in PENDING status and may change rapidly.
     */
    public Mono<LoanApplicationDTO> submitApplication(String userId, LoanApplicationDTO application) {
        application.setUserId(userId);
        application.setStatus("PENDING");
        application.setCreatedAt(LocalDateTime.now());
        application.setUpdatedAt(LocalDateTime.now());

        log.info("Submitting loan application for user={} tier={} amount={}",
                userId, application.getTierType(), application.getRequestedAmount());

        return coreLoanClient.submitLoanApplication(userId, application)
                .doOnNext(saved -> log.info("Application created: id={}", saved.getApplicationId()))
                .doOnError(e  -> log.error("Submit failed for user={}: {}", userId, e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Get
    // -------------------------------------------------------------------------

    /**
     * Fetches an application by ID, using Redis as a read-through cache.
     * Cache TTL is 5 minutes — short enough to reflect status changes quickly.
     */
    public Mono<LoanApplicationDTO> getApplication(String userId, String applicationId) {
        String cacheKey = APP_CACHE_KEY_PREFIX + applicationId;

        // Mono.defer() makes the switchIfEmpty branch lazy — coreLoanClient is
        // only invoked when the cache actually misses, not on every subscription.
        return cacheService.get(cacheKey, LoanApplicationDTO.class)
                .switchIfEmpty(Mono.defer(() ->
                    coreLoanClient.getLoanApplication(userId, applicationId)
                            .flatMap(app ->
                                cacheService.set(cacheKey, app, APPLICATION_CACHE_TTL)
                                        .thenReturn(app)
                            )
                            .doOnError(e -> log.error("Get failed id={}: {}", applicationId, e.getMessage()))
                ));
    }

    // -------------------------------------------------------------------------
    // Approve / Reject  (admin operations — cache is invalidated on change)
    // -------------------------------------------------------------------------

    public Mono<LoanApplicationDTO> approveApplication(String applicationId) {
        log.info("Approving application id={}", applicationId);

        return coreLoanClient.approveLoanApplication(applicationId)
                .flatMap(app -> invalidateCache(applicationId).thenReturn(app))
                .doOnNext(app -> log.info("Approved: id={} status={}", app.getApplicationId(), app.getStatus()))
                .doOnError(e  -> log.error("Approve failed id={}: {}", applicationId, e.getMessage()));
    }

    public Mono<LoanApplicationDTO> rejectApplication(String applicationId, String reason) {
        log.info("Rejecting application id={} reason={}", applicationId, reason);

        return coreLoanClient.rejectLoanApplication(applicationId, reason)
                .flatMap(app -> invalidateCache(applicationId).thenReturn(app))
                .doOnNext(app -> log.info("Rejected: id={} status={}", app.getApplicationId(), app.getStatus()))
                .doOnError(e  -> log.error("Reject failed id={}: {}", applicationId, e.getMessage()));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Mono<Long> invalidateCache(String applicationId) {
        return cacheService.delete(APP_CACHE_KEY_PREFIX + applicationId)
                .doOnNext(n -> log.debug("Evicted cache for application id={}", applicationId));
    }
}
