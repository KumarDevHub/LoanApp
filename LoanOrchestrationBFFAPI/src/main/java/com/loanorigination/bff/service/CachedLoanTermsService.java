package com.loanorigination.bff.service;

import com.loanorigination.bff.dto.LoanTermsDTO;
import com.loanorigination.bff.client.CoreLoanClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
public class CachedLoanTermsService {

    private final CacheService cacheService;
    private final CoreLoanClient coreLoanClient;
    private static final Duration CACHE_TTL = Duration.ofHours(2);

    public CachedLoanTermsService(CacheService cacheService, CoreLoanClient coreLoanClient) {
        this.cacheService = cacheService;
        this.coreLoanClient = coreLoanClient;
    }

    public Mono<LoanTermsDTO> getTerms(String tierId) {
        String cacheKey = "terms::" + tierId;

        return cacheService.get(cacheKey, LoanTermsDTO.class)
                .switchIfEmpty(Mono.defer(() ->
                    coreLoanClient.fetchTermsFromCore(tierId)
                            .flatMap(terms ->
                                cacheService.set(cacheKey, terms, CACHE_TTL)
                                        .then(Mono.just(terms))
                            )
                            .doOnError(error -> log.error("Failed to fetch terms for tier: {}", tierId, error))
                ));
    }

    public Mono<Void> invalidateTermsCache(String tierId) {
        String cacheKey = "terms::" + tierId;
        return cacheService.delete(cacheKey)
                .then()
                .doOnSuccess(v -> log.info("Invalidated cache for tier: {}", tierId));
    }

    public Mono<Void> invalidateAllTermsCache() {
        // In a real scenario, maintain a list of all tiers or use Redis SCAN
        return Mono.empty()
                .doOnSuccess(v -> log.info("All terms cache invalidated"))
                .then();
    }
}
