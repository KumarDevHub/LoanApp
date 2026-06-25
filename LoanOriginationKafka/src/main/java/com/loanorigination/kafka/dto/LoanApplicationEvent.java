package com.loanorigination.kafka.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoanApplicationEvent {

    /** Discriminator so consumers can route/filter events by type */
    private String eventType;

    private String applicationId;
    private String userId;
    private String status;
    private Double requestedAmount;
    private String tierType;
    private String purpose;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
    private LocalDateTime timestamp;
}
