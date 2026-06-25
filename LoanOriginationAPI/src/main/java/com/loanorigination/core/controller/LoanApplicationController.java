package com.loanorigination.core.controller;

import com.loanorigination.core.dto.ApiResponse;
import com.loanorigination.core.dto.LoanApplicationDTO;
import com.loanorigination.core.service.LoanApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loan-applications")
@RequiredArgsConstructor
@Slf4j
public class LoanApplicationController {

    private final LoanApplicationService service;

    // ── POST /api/v1/loan-applications ────────────────────────────────────────
    @PostMapping
    public ResponseEntity<ApiResponse<LoanApplicationDTO>> submit(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody LoanApplicationDTO request) {
        log.info("Received loan application from user {}", userId);
        LoanApplicationDTO created = service.submit(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Loan application submitted successfully"));
    }

    // ── GET /api/v1/loan-applications/{applicationId} ─────────────────────────
    @GetMapping("/{applicationId}")
    public ResponseEntity<ApiResponse<LoanApplicationDTO>> getById(
            @PathVariable String applicationId) {
        return service.findById(applicationId)
                .map(dto -> ResponseEntity.ok(ApiResponse.ok(dto)))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Application not found", "APPLICATION_NOT_FOUND")));
    }

    // ── GET /api/v1/loan-applications?userId={userId} ─────────────────────────
    @GetMapping
    public ResponseEntity<ApiResponse<List<LoanApplicationDTO>>> listByUser(
            @RequestParam String userId) {
        List<LoanApplicationDTO> applications = service.findByUserId(userId);
        return ResponseEntity.ok(ApiResponse.ok(applications));
    }

    // ── PUT /api/v1/loan-applications/{applicationId}/approve ─────────────────
    @PutMapping("/{applicationId}/approve")
    public ResponseEntity<ApiResponse<LoanApplicationDTO>> approve(
            @PathVariable String applicationId) {
        return service.approve(applicationId)
                .map(dto -> ResponseEntity.ok(ApiResponse.ok(dto, "Application approved")))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Application not found", "APPLICATION_NOT_FOUND")));
    }

    // ── PUT /api/v1/loan-applications/{applicationId}/reject ──────────────────
    @PutMapping("/{applicationId}/reject")
    public ResponseEntity<ApiResponse<LoanApplicationDTO>> reject(
            @PathVariable String applicationId) {
        return service.reject(applicationId)
                .map(dto -> ResponseEntity.ok(ApiResponse.ok(dto, "Application rejected")))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponse.error("Application not found", "APPLICATION_NOT_FOUND")));
    }
}
