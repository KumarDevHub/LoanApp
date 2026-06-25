package com.loanorigination.kafka.service;

import com.loanorigination.kafka.dto.LoanApplicationEvent;
import com.loanorigination.kafka.producer.LoanApplicationProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanEventService {

    private final LoanApplicationProducer producer;

    public void publishLoanApplicationSubmitted(LoanApplicationEvent inbound) {
        LoanApplicationEvent event = LoanApplicationEvent.builder()
                .eventType("LOAN_APPLICATION_SUBMITTED")
                .applicationId(inbound.getApplicationId())
                .userId(inbound.getUserId())
                .status(inbound.getStatus() != null ? inbound.getStatus() : "PENDING")
                .requestedAmount(inbound.getRequestedAmount())
                .tierType(inbound.getTierType())
                .purpose(inbound.getPurpose())
                .metadata(inbound.getMetadata())
                .createdAt(inbound.getCreatedAt())
                .timestamp(LocalDateTime.now())
                .build();

        producer.publish(event);
    }
}
