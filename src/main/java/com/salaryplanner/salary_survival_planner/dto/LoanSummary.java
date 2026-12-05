
package com.salaryplanner.salary_survival_planner.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoanSummary {

    private Long loanId;

    private Long commitmentId;

    private String lenderName;

    private String loanType;

    private BigDecimal originalPrincipal;

    private BigDecimal outstandingPrincipal;

    private BigDecimal annualInterestRate;

    private BigDecimal emiAmount;

    private Integer tenureMonths;

    private Integer totalEmis;

    private Integer paidEmis;

    private Integer remainingEmis;

    private BigDecimal totalPrincipalPaid;

    private BigDecimal totalInterestPaid;

    private BigDecimal remainingInterest;

    private LocalDate nextEmiDueDate;

    private String status;
}
