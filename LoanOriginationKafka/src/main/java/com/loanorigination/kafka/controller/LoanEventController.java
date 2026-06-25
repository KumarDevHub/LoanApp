package com.loanorigination.kafka.controller;

import com.loanorigination.kafka.dto.ApiResponse;
import com.loanorigination.kafka.dto.LoanApplicationEvent;
import com.loanorigination.kafka.service.LoanEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Slf4j
public class LoanEventController {

    private final LoanEventService eventService;

    /**
     * Called by LoanOriginationAPI after persisting a new application.
     * Publishes a LOAN_APPLICATION_SUBMITTED event to the Kafka topic.
     */
    @PostMapping("/loan-application")
    public ResponseEntity<ApiResponse<Void>> publishLoanApplication(
            @RequestBody LoanApplicationEvent event) {
        log.info("Received publish request for application {}", event.getApplicationId());
        eventService.publishLoanApplicationSubmitted(event);
        return ResponseEntity.accepted()
                .body(ApiResponse.ok("Event accepted for publishing"));
    }
}
