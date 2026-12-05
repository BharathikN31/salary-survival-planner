
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SalaryRequest {

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotNull
    private LocalDate salaryDate;

    @NotNull(message = "Select the bank account receiving salary")
    private Long bankAccountId;
}
