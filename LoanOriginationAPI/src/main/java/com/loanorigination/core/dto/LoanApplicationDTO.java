package com.loanorigination.core.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoanApplicationDTO {

    private String applicationId;
    private String userId;

    private String status;

    @NotNull(message = "Requested amount is required")
    @DecimalMin(value = "1.0", message = "Requested amount must be greater than 0")
    private Double requestedAmount;

    @NotBlank(message = "Tier type is required")
    private String tierType;

    private String purpose;

    /** Applicant personal/employment details stored as a flexible map */
    private Map<String, Object> metadata;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
