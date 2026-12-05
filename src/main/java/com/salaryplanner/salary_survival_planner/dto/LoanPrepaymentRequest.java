
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoanPrepaymentRequest {

    @NotNull
    @Positive
    private BigDecimal amount;

    @NotNull
    private LocalDate paymentDate;

    @NotNull
    private Long bankAccountId;

    @NotBlank
    @Pattern(regexp = "(?i)REDUCE_EMI|REDUCE_TENURE")
    private String repaymentStrategy;

    @Size(max = 250)
    private String description;
}
