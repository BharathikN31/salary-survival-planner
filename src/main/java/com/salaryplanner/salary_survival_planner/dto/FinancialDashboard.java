
package com.salaryplanner.salary_survival_planner.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class FinancialDashboard {

    private Long userId;

    private FinancialSummary financialSummary;

    // Actual combined bank account balance
    private BigDecimal totalBankBalance;

    // Actual contributions minus withdrawals
    private BigDecimal totalSavings;

    // Actual investment contributions minus withdrawals
    private BigDecimal totalInvestments;

    // Current salary-cycle plan
    private SalaryCyclePlan currentSalaryCycle;

    private List<SavingsGoalProgress> savingsGoals;

    private List<OverspendingAlert> overspendingAlerts;

    private List<PaymentReminder> paymentReminders;
}
