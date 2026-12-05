
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.DailySpendingSummary;
import com.salaryplanner.salary_survival_planner.entity.Expense;
import com.salaryplanner.salary_survival_planner.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class DailySpendingTrackerService {

    private final ExpenseRepository expenseRepository;
    private final SalaryCyclePlannerService salaryCyclePlannerService;
    private final CurrentUserService currentUserService;

    public DailySpendingTrackerService(
            ExpenseRepository expenseRepository,
            SalaryCyclePlannerService salaryCyclePlannerService,
            CurrentUserService currentUserService) {

        this.expenseRepository = expenseRepository;
        this.salaryCyclePlannerService = salaryCyclePlannerService;
        this.currentUserService = currentUserService;
    }

    public DailySpendingSummary getDailySpendingSummary(
            LocalDate spendingDate) {

        if (spendingDate == null) {
            throw new IllegalArgumentException(
                    "Spending date is required");
        }

        Long userId = currentUserService.getCurrentUserId();

        List<Expense> expenses =
                expenseRepository.findByUserId(userId);

        BigDecimal totalSpent = BigDecimal.ZERO;

        for (Expense expense : expenses) {

            if (spendingDate.equals(expense.getExpenseDate())
                    && expense.getAmount() != null) {

                totalSpent = totalSpent.add(expense.getAmount());
            }
        }

        // Limit is calculated for the selected date and its salary cycle.
        BigDecimal safeDailyLimit =
                salaryCyclePlannerService
                        .getDailySpendingLimitForDate(spendingDate);

        BigDecimal remainingLimit = safeDailyLimit
                .subtract(totalSpent)
                .max(BigDecimal.ZERO);

        BigDecimal exceededAmount = totalSpent
                .subtract(safeDailyLimit)
                .max(BigDecimal.ZERO);

        String spendingStatus;

        if (exceededAmount.compareTo(BigDecimal.ZERO) > 0) {
            spendingStatus = "LIMIT EXCEEDED";
        } else if (remainingLimit.compareTo(BigDecimal.ZERO) == 0) {
            spendingStatus = "LIMIT REACHED";
        } else {
            spendingStatus = "WITHIN LIMIT";
        }

        DailySpendingSummary summary = new DailySpendingSummary();

        summary.setUserId(userId);
        summary.setSpendingDate(spendingDate);
        summary.setSafeDailyLimit(safeDailyLimit);
        summary.setTotalSpent(totalSpent);
        summary.setRemainingLimit(remainingLimit);
        summary.setExceededAmount(exceededAmount);
        summary.setSpendingStatus(spendingStatus);

        return summary;
    }
}
