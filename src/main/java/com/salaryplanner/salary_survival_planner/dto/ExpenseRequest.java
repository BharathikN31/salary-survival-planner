
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ExpenseRequest {

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotBlank
    @Size(max = 50)
    private String category;

    @NotNull
    private LocalDate expenseDate;

    @NotNull(message = "Select the bank account")
    private Long bankAccountId;
}
