
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CommitmentOccurrencePaymentRequest {

    @NotNull(message = "Bank account ID is required")
    @Positive(message = "Bank account ID must be positive")
    private Long bankAccountId;

    @NotNull(message = "Payment date is required")
    private LocalDate paidDate;
}