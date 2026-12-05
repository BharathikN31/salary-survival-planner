
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class InvestmentTransactionRequest {

    private Long savingsGoalId;

    @NotBlank
    @Pattern(regexp = "(?i)SAVINGS|INVESTMENT")
    private String category;

    @NotBlank
    @Pattern(regexp = "(?i)CONTRIBUTION|WITHDRAWAL")
    private String transactionType;

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotNull
    private LocalDate transactionDate;

    @NotNull
    private Long bankAccountId;

    @Size(max = 250)
    private String description;
}
