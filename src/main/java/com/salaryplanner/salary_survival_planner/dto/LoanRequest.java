
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoanRequest {

    @NotBlank
    @Size(max = 100)
    private String lenderName;

    @NotBlank
    private String loanType;

    @NotNull
    @Positive
    private BigDecimal originalPrincipal;

    @NotNull
    @DecimalMin("0.0")
    @Digits(integer = 4, fraction = 4)
    private BigDecimal annualInterestRate;

    @NotBlank
    @Pattern(regexp = "(?i)REDUCING_BALANCE|FLAT")
    private String interestMethod;

    @NotNull
    @Positive
    private Integer tenureMonths;

    @NotNull
    @Positive
    private BigDecimal emiAmount;

    @NotNull
    private LocalDate loanStartDate;

    @NotNull
    private LocalDate firstEmiDate;

    @NotNull
    @Min(1)
    @Max(31)
    private Integer dueDay;
}
