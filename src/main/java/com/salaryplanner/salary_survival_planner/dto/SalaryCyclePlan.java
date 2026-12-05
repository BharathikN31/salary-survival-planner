
package com.salaryplanner.salary_survival_planner.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class SalaryCyclePlan {

    private Long userId;
    private Long salaryCycleId;
    private BigDecimal salaryAmount;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate nextSalaryDate;

    private BigDecimal totalCommitments;
    private BigDecimal plannedSavings;
    private BigDecimal availableForExpenses;
    private BigDecimal totalExpenses;

    // Never negative
    private BigDecimal remainingSpendingAllowance;

    // Overspending shown separately as a positive amount
    private BigDecimal overspendingAmount;

    private BigDecimal dailySpendingLimit;
    private Long daysInSalaryCycle;
    private Long daysRemaining;
    private String status;
}
