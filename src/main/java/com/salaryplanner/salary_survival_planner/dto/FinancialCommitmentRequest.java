
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class FinancialCommitmentRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotNull
    private LocalDate dueDate;

    @NotNull
    private Boolean recurring;

    // ONCE, WEEKLY, MONTHLY, YEARLY
    private String frequency;

    // GENERAL or EMI
    @NotBlank
    @Pattern(regexp = "(?i)GENERAL|EMI")
    private String commitmentType;

    private LocalDate endDate;
}
