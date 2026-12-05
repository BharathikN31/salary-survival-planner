
package com.salaryplanner.salary_survival_planner.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FinancialSummary {

    private Long userId;

    private BigDecimal totalSalary;

    private BigDecimal totalCommitments;

    private BigDecimal totalExpenses;

    private BigDecimal totalBudgetAllocated;

    // Actual investment total, net of withdrawals
    private BigDecimal totalInvested;

    // Actual savings total, net of withdrawals
    private BigDecimal totalSavings;

    // Actual investments total, net of withdrawals
    private BigDecimal totalInvestments;

    private BigDecimal remainingBalance;

    private BigDecimal safeDailyLimit;

    private Long daysUntilSalary;
}
