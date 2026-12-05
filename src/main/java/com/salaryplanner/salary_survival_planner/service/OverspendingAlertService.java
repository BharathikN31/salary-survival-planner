
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.OverspendingAlert;
import com.salaryplanner.salary_survival_planner.entity.Budget;
import com.salaryplanner.salary_survival_planner.entity.Expense;
import com.salaryplanner.salary_survival_planner.repository.BudgetRepository;
import com.salaryplanner.salary_survival_planner.repository.ExpenseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class OverspendingAlertService {

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CurrentUserService currentUserService;

    public List<OverspendingAlert> getOverspendingAlerts() {

        Long userId = currentUserService.getCurrentUserId();

        List<Budget> budgets = budgetRepository.findByUserId(userId);
        List<Expense> expenses = expenseRepository.findByUserId(userId);

        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate monthEnd = today.withDayOfMonth(today.lengthOfMonth());

        List<OverspendingAlert> alerts = new ArrayList<>();

        for (Budget budget : budgets) {

            if (budget.getCategory() == null
                    || budget.getMonthlyLimit() == null) {
                continue;
            }

            BigDecimal totalSpent = BigDecimal.ZERO;

            for (Expense expense : expenses) {

                if (expense.getCategory() != null
                        && expense.getExpenseDate() != null
                        && expense.getAmount() != null
                        && expense.getCategory().equalsIgnoreCase(
                        budget.getCategory())
                        && !expense.getExpenseDate().isBefore(monthStart)
                        && !expense.getExpenseDate().isAfter(monthEnd)) {

                    totalSpent = totalSpent.add(expense.getAmount());
                }
            }

            if (totalSpent.compareTo(budget.getMonthlyLimit()) >= 0) {

                BigDecimal overspentAmount =
                        totalSpent.subtract(budget.getMonthlyLimit());

                OverspendingAlert alert = new OverspendingAlert();
                alert.setUserId(userId);
                alert.setCategory(budget.getCategory());
                alert.setMonthlyLimit(budget.getMonthlyLimit());
                alert.setTotalSpent(totalSpent);
                alert.setOverspentAmount(overspentAmount);

                if (overspentAmount.compareTo(BigDecimal.ZERO) > 0) {
                    alert.setAlertMessage(
                            "You exceeded your " + budget.getCategory()
                                    + " budget by " + overspentAmount);
                } else {
                    alert.setAlertMessage(
                            "You have reached your " + budget.getCategory()
                                    + " budget limit");
                }

                alerts.add(alert);
            }
        }

        return alerts;
    }
}
