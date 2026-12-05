
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.SavingsContributionPlan;
import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.entity.SavingsGoal;
import com.salaryplanner.salary_survival_planner.repository.InvestmentTransactionRepository;
import com.salaryplanner.salary_survival_planner.repository.SavingsGoalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class SavingsContributionPlannerService {

    @Autowired
    private SavingsGoalRepository savingsGoalRepository;

    @Autowired
    private InvestmentTransactionRepository transactionRepository;

    @Autowired
    private CurrentUserService currentUserService;

    public List<SavingsContributionPlan> getContributionPlans() {

        Long userId = currentUserService.getCurrentUserId();

        List<SavingsGoal> goals = savingsGoalRepository.findByUserId(userId);
        List<SavingsContributionPlan> plans = new ArrayList<>();

        LocalDate today = LocalDate.now();

        for (SavingsGoal goal : goals) {

            BigDecimal totalAmount = goal.getTotalAmount() == null
                    ? BigDecimal.ZERO : goal.getTotalAmount();

            BigDecimal netInvestedAmount = BigDecimal.ZERO;

            List<InvestmentTransaction> transactions =
                    transactionRepository.findBySavingsGoalIdAndUserId(
                            goal.getId(), userId);

            for (InvestmentTransaction transaction : transactions) {

                if (transaction.getCategory() == null
                        || transaction.getTransactionType() == null
                        || transaction.getAmount() == null) {
                    continue;
                }

                if (!"INVESTMENT".equalsIgnoreCase(
                        transaction.getCategory().trim())) {
                    continue;
                }

                String type = transaction.getTransactionType()
                        .trim().toUpperCase(Locale.ROOT);

                if (type.equals("CONTRIBUTION")) {
                    netInvestedAmount =
                            netInvestedAmount.add(transaction.getAmount());
                } else if (type.equals("WITHDRAWAL")) {
                    netInvestedAmount =
                            netInvestedAmount.subtract(transaction.getAmount());
                }
            }

            BigDecimal remainingAmount =
                    totalAmount.subtract(netInvestedAmount);

            if (remainingAmount.compareTo(BigDecimal.ZERO) < 0) {
                remainingAmount = BigDecimal.ZERO;
            }

            long daysRemaining = goal.getTargetDate() == null
                    ? 0
                    : ChronoUnit.DAYS.between(today, goal.getTargetDate());

            long monthsRemaining = Math.max(
                    1, (long) Math.ceil(Math.max(0, daysRemaining) / 30.0));

            BigDecimal dailyContribution = BigDecimal.ZERO;
            BigDecimal monthlyContribution = BigDecimal.ZERO;

            String planStatus;

            if (remainingAmount.compareTo(BigDecimal.ZERO) == 0) {
                planStatus = "GOAL ACHIEVED";
            } else if (goal.getTargetDate() == null || daysRemaining <= 0) {
                planStatus = "TARGET DATE PASSED";
            } else {
                dailyContribution = remainingAmount.divide(
                        BigDecimal.valueOf(daysRemaining),
                        2,
                        RoundingMode.UP);

                monthlyContribution = remainingAmount.divide(
                        BigDecimal.valueOf(monthsRemaining),
                        2,
                        RoundingMode.UP);

                planStatus = "CONTRIBUTION REQUIRED";
            }

            SavingsContributionPlan plan = new SavingsContributionPlan();
            plan.setUserId(userId);
            plan.setGoalId(goal.getId());
            plan.setGoalName(goal.getName());
            plan.setTargetAmount(totalAmount);
            plan.setInvestedAmount(netInvestedAmount);
            plan.setRemainingAmount(remainingAmount);
            plan.setTargetDate(goal.getTargetDate());
            plan.setDaysRemaining(Math.max(0, daysRemaining));
            plan.setMonthsRemaining(monthsRemaining);
            plan.setRequiredDailyContribution(dailyContribution);
            plan.setRequiredMonthlyContribution(monthlyContribution);
            plan.setPlanStatus(planStatus);

            plans.add(plan);
        }

        return plans;
    }
}
