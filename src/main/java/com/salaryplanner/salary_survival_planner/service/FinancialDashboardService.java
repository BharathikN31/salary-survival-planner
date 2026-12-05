package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class FinancialDashboardService {

    private final FinancialSummaryService financialSummaryService;
    private final SavingsGoalProgressService savingsGoalProgressService;
    private final OverspendingAlertService overspendingAlertService;
    private final PaymentReminderService paymentReminderService;
    private final BankAccountService bankAccountService;
    private final SalaryCyclePlannerService salaryCyclePlannerService;
    private final CurrentUserService currentUserService;

    public FinancialDashboardService(
            FinancialSummaryService financialSummaryService,
            SavingsGoalProgressService savingsGoalProgressService,
            OverspendingAlertService overspendingAlertService,
            PaymentReminderService paymentReminderService,
            BankAccountService bankAccountService,
            SalaryCyclePlannerService salaryCyclePlannerService,
            CurrentUserService currentUserService) {

        this.financialSummaryService = financialSummaryService;
        this.savingsGoalProgressService = savingsGoalProgressService;
        this.overspendingAlertService = overspendingAlertService;
        this.paymentReminderService = paymentReminderService;
        this.bankAccountService = bankAccountService;
        this.salaryCyclePlannerService = salaryCyclePlannerService;
        this.currentUserService = currentUserService;
    }

    public FinancialDashboard getDashboard() {

        Long userId = currentUserService.getCurrentUserId();

        FinancialSummary summary =
                financialSummaryService.getFinancialSummary();

        FinancialDashboard dashboard = new FinancialDashboard();

        dashboard.setUserId(userId);
        dashboard.setFinancialSummary(summary);

        // Actual combined bank balances.
        dashboard.setTotalBankBalance(
                bankAccountService.getTotalBalance()
        );

        // Actual contributions minus withdrawals.
        dashboard.setTotalSavings(summary.getTotalSavings());
        dashboard.setTotalInvestments(summary.getTotalInvestments());

        // Current salary-cycle allowance.
        dashboard.setCurrentSalaryCycle(
                salaryCyclePlannerService.getCurrentSalaryCyclePlan()
        );

        dashboard.setSavingsGoals(
                savingsGoalProgressService.getSavingsGoalProgress()
        );

        dashboard.setOverspendingAlerts(
                overspendingAlertService.getOverspendingAlerts()
        );

        dashboard.setPaymentReminders(
                paymentReminderService.getPaymentReminders()
        );

        return dashboard;
    }
}