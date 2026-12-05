
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.FinancialHealthScore;
import com.salaryplanner.salary_survival_planner.dto.FinancialRecommendation;
import com.salaryplanner.salary_survival_planner.dto.FinancialSummary;
import com.salaryplanner.salary_survival_planner.dto.OverspendingAlert;
import com.salaryplanner.salary_survival_planner.dto.PaymentReminder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class FinancialRecommendationService {

    @Autowired
    private FinancialSummaryService financialSummaryService;

    @Autowired
    private OverspendingAlertService overspendingAlertService;

    @Autowired
    private PaymentReminderService paymentReminderService;

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private FinancialHealthScoreService financialHealthScoreService;

    public List<FinancialRecommendation> getRecommendations() {

        Long userId = currentUserService.getCurrentUserId();

        List<FinancialRecommendation> recommendations = new ArrayList<>();

        FinancialSummary summary =
                financialSummaryService.getFinancialSummary();

        List<OverspendingAlert> alerts =
                overspendingAlertService.getOverspendingAlerts();

        List<PaymentReminder> reminders =
                paymentReminderService.getPaymentReminders();

        FinancialHealthScore healthScore =
                financialHealthScoreService.calculateHealthScore();

        if (!alerts.isEmpty()) {
            addRecommendation(
                    recommendations, userId,
                    "EXPENSE MANAGEMENT",
                    "Review categories that have reached or exceeded their monthly budget.",
                    "HIGH");
        }

        if (!reminders.isEmpty()) {
            addRecommendation(
                    recommendations, userId,
                    "PAYMENT MANAGEMENT",
                    "Review upcoming and overdue payments and ensure the required funds are available.",
                    "HIGH");
        }

        BigDecimal remainingAllowance = summary.getRemainingBalance();

        if (remainingAllowance != null
                && remainingAllowance.compareTo(BigDecimal.ZERO) < 0) {
            addRecommendation(
                    recommendations, userId,
                    "CASH FLOW",
                    "Your current salary-cycle spending allowance is negative. Review expenses and commitments for this cycle.",
                    "HIGH");
        } else if (remainingAllowance != null
                && remainingAllowance.compareTo(BigDecimal.ZERO) == 0) {
            addRecommendation(
                    recommendations, userId,
                    "CASH FLOW",
                    "Your current salary-cycle spending allowance has been used. Avoid additional discretionary spending.",
                    "MEDIUM");
        }

        if (healthScore.getHealthScore() != null
                && healthScore.getHealthScore() < 50) {
            addRecommendation(
                    recommendations, userId,
                    "FINANCIAL HEALTH",
                    "Review your expense-to-income and commitment-to-income ratios. Prioritise essential expenses and obligations.",
                    "HIGH");
        }

        if (healthScore.getSavingsRatio() != null
                && healthScore.getSavingsRatio().compareTo(
                BigDecimal.valueOf(20)) < 0) {
            addRecommendation(
                    recommendations, userId,
                    "SAVINGS",
                    "Review your actual savings contributions and monthly savings target. Keep savings separate from unspent bank balance.",
                    "MEDIUM");
        }

        if (recommendations.isEmpty()) {
            addRecommendation(
                    recommendations, userId,
                    "FINANCIAL PLANNING",
                    "Continue tracking expenses, reviewing your budget and updating your financial goals regularly.",
                    "LOW");
        }

        return recommendations;
    }

    private void addRecommendation(
            List<FinancialRecommendation> recommendations,
            Long userId,
            String category,
            String recommendationText,
            String priority) {

        FinancialRecommendation recommendation =
                new FinancialRecommendation();

        recommendation.setUserId(userId);
        recommendation.setCategory(category);
        recommendation.setRecommendation(recommendationText);
        recommendation.setPriority(priority);

        recommendations.add(recommendation);
    }
}
