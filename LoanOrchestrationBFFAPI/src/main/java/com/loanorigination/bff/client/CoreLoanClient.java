package com.loanorigination.bff.client;

import com.loanorigination.bff.dto.ApiResponse;
import com.loanorigination.bff.dto.LoanApplicationDTO;
import com.loanorigination.bff.dto.LoanTermsDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class CoreLoanClient {

    private final WebClient webClient;

    @Value("${core.loan.api.url:http://localhost:8081}")
    private String coreLoanApiUrl;

    public CoreLoanClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public Mono<LoanTermsDTO> fetchTermsFromCore(String tierId) {
        return webClient.get()
                .uri(coreLoanApiUrl + "/api/v1/loan-terms/{tierId}", tierId)
                .retrieve()
                .bodyToMono(LoanTermsDTO.class)
                .doOnNext(terms -> log.info("Fetched loan terms from core API for tier: {}", tierId))
                .doOnError(error -> log.error("Failed to fetch loan terms from core API for tier: {}", tierId, error))
                .onErrorResume(error -> {
                    // Fallback response when core API is unavailable
                    log.warn("Returning default fallback terms for tier: {}", tierId);
                    return Mono.just(createFallbackTerms(tierId));
                });
    }

    /**
     * Lists all loan applications for a given user.
     * LoanOriginationAPI wraps its response in ApiResponse<List<LoanApplicationDTO>>.
     * Falls back to an empty stream when the core API is unavailable.
     */
    public Flux<LoanApplicationDTO> getUserApplications(String userId) {
        return webClient.get()
                .uri(coreLoanApiUrl + "/api/v1/loan-applications?userId={userId}", userId)
                .header("X-User-Id", userId)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<List<LoanApplicationDTO>>>() {})
                .flatMapMany(resp -> {
                    List<LoanApplicationDTO> data = resp.getData();
                    return data != null ? Flux.fromIterable(data) : Flux.empty();
                })
                .doOnNext(app  -> log.info("Fetched application {} for user={}", app.getApplicationId(), userId))
                .doOnError(err -> log.error("Failed to list applications for user={}: {}", userId, err.getMessage()))
                .onErrorResume(err -> {
                    log.warn("Core API unavailable — returning empty list for user={}", userId);
                    return Flux.empty();
                });
    }

    public Mono<LoanApplicationDTO> submitLoanApplication(String userId, LoanApplicationDTO application) {
        return webClient.post()
                .uri(coreLoanApiUrl + "/api/v1/loan-applications")
                .header("X-User-Id", userId)
                .bodyValue(application)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<LoanApplicationDTO>>() {})
                .flatMap(resp -> resp.getData() != null ? Mono.just(resp.getData()) : Mono.empty())
                .doOnNext(app -> log.info("Loan application submitted for user: {}", userId))
                .doOnError(error -> log.error("Failed to submit loan application for user: {}", userId, error));
    }

    public Mono<LoanApplicationDTO> getLoanApplication(String userId, String applicationId) {
        return webClient.get()
                .uri(coreLoanApiUrl + "/api/v1/loan-applications/{applicationId}", applicationId)
                .header("X-User-Id", userId)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<LoanApplicationDTO>>() {})
                .flatMap(resp -> resp.getData() != null ? Mono.just(resp.getData()) : Mono.empty())
                .doOnNext(app -> log.info("Fetched loan application: {}", applicationId))
                .doOnError(error -> log.error("Failed to fetch loan application: {}", applicationId, error))
                .onErrorResume(error -> {
                    log.warn("Core API unavailable — cannot fetch application id={}", applicationId);
                    return Mono.empty();
                });
    }

    public Mono<LoanApplicationDTO> approveLoanApplication(String applicationId) {
        return webClient.put()
                .uri(coreLoanApiUrl + "/api/v1/loan-applications/{applicationId}/approve", applicationId)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<LoanApplicationDTO>>() {})
                .flatMap(resp -> resp.getData() != null ? Mono.just(resp.getData()) : Mono.empty())
                .doOnNext(app -> log.info("Loan application approved: {}", applicationId))
                .doOnError(error -> log.error("Failed to approve loan application: {}", applicationId, error))
                .onErrorResume(error -> {
                    log.warn("Core API unavailable — cannot approve application id={}", applicationId);
                    return Mono.empty();
                });
    }

    public Mono<LoanApplicationDTO> rejectLoanApplication(String applicationId, String reason) {
        return webClient.put()
                .uri(coreLoanApiUrl + "/api/v1/loan-applications/{applicationId}/reject", applicationId)
                .header("X-Rejection-Reason", reason)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<LoanApplicationDTO>>() {})
                .flatMap(resp -> resp.getData() != null ? Mono.just(resp.getData()) : Mono.empty())
                .doOnNext(app -> log.info("Loan application rejected: {}", applicationId))
                .doOnError(error -> log.error("Failed to reject loan application: {}", applicationId, error))
                .onErrorResume(error -> {
                    log.warn("Core API unavailable — cannot reject application id={}", applicationId);
                    return Mono.empty();
                });
    }

    private LoanTermsDTO createFallbackTerms(String tierId) {
        return LoanTermsDTO.builder()
                .tierId(tierId)
                .tierName("Fallback Tier: " + tierId)
                .minAmount(10000.0)
                .maxAmount(100000.0)
                .interestRate(12.5)
                .termMonths(24)
                .description("Fallback terms - service temporarily unavailable")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
