package com.loanorigination.core.service;

import com.loanorigination.core.client.KafkaServiceClient;
import com.loanorigination.core.dto.LoanApplicationDTO;
import com.loanorigination.core.entity.LoanApplication;
import com.loanorigination.core.repository.LoanApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanApplicationService {

    private final LoanApplicationRepository repository;
    private final KafkaServiceClient kafkaServiceClient;

    // ── Submit ────────────────────────────────────────────────────────────────

    @Transactional
    public LoanApplicationDTO submit(String userId, LoanApplicationDTO request) {
        LoanApplication entity = LoanApplication.builder()
                .applicationId(UUID.randomUUID().toString())
                .userId(userId)
                .status("PENDING")
                .requestedAmount(request.getRequestedAmount())
                .tierType(request.getTierType())
                .purpose(request.getPurpose())
                .metadata(request.getMetadata())
                .build();

        LoanApplication saved = repository.save(entity);
        log.info("Saved loan application {} for user {}", saved.getApplicationId(), userId);

        LoanApplicationDTO dto = toDto(saved);

        // Best-effort publish — errors are swallowed inside the client
        kafkaServiceClient.publishLoanApplication(dto);

        return dto;
    }

    // ── Retrieve ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Optional<LoanApplicationDTO> findById(String applicationId) {
        return repository.findById(applicationId).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationDTO> findByUserId(String userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    // ── Status transitions ────────────────────────────────────────────────────

    @Transactional
    public Optional<LoanApplicationDTO> approve(String applicationId) {
        return updateStatus(applicationId, "APPROVED");
    }

    @Transactional
    public Optional<LoanApplicationDTO> reject(String applicationId) {
        return updateStatus(applicationId, "REJECTED");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Optional<LoanApplicationDTO> updateStatus(String applicationId, String newStatus) {
        return repository.findById(applicationId)
                .map(entity -> {
                    entity.setStatus(newStatus);
                    LoanApplication updated = repository.save(entity);
                    log.info("Application {} status → {}", applicationId, newStatus);
                    return toDto(updated);
                });
    }

    private LoanApplicationDTO toDto(LoanApplication entity) {
        return LoanApplicationDTO.builder()
                .applicationId(entity.getApplicationId())
                .userId(entity.getUserId())
                .status(entity.getStatus())
                .requestedAmount(entity.getRequestedAmount())
                .tierType(entity.getTierType())
                .purpose(entity.getPurpose())
                .metadata(entity.getMetadata())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
