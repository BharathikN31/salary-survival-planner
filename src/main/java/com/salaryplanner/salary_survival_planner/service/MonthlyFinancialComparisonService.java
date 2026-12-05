
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.MonthlyFinancialComparison;
import com.salaryplanner.salary_survival_planner.entity.CommitmentOccurrence;
import com.salaryplanner.salary_survival_planner.entity.Expense;
import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.entity.Salary;
import com.salaryplanner.salary_survival_planner.repository.CommitmentOccurrenceRepository;
import com.salaryplanner.salary_survival_planner.repository.ExpenseRepository;
import com.salaryplanner.salary_survival_planner.repository.InvestmentTransactionRepository;
import com.salaryplanner.salary_survival_planner.repository.SalaryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class MonthlyFinancialComparisonService {

    @Autowired
    private SalaryRepository salaryRepository;

    @Autowired
    private CommitmentOccurrenceRepository occurrenceRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private InvestmentTransactionRepository transactionRepository;

    @Autowired
    private CurrentUserService currentUserService;

    public List<MonthlyFinancialComparison> compareMonths(
            int previousMonth,
            int previousYear,
            int currentMonth,
            int currentYear) {

        validateMonth(previousMonth, previousYear);
        validateMonth(currentMonth, currentYear);

        Long userId = currentUserService.getCurrentUserId();

        BigDecimal previousIncome =
                calculateSalary(userId, previousMonth, previousYear);
        BigDecimal currentIncome =
                calculateSalary(userId, currentMonth, currentYear);

        BigDecimal previousCommitments =
                calculateCommitments(userId, previousMonth, previousYear);
        BigDecimal currentCommitments =
                calculateCommitments(userId, currentMonth, currentYear);

        BigDecimal previousExpenses =
                calculateExpenses(userId, previousMonth, previousYear);
        BigDecimal currentExpenses =
                calculateExpenses(userId, currentMonth, currentYear);

        BigDecimal previousSavings =
                calculateTransactionTotal(
                        userId, "SAVINGS", previousMonth, previousYear);
        BigDecimal currentSavings =
                calculateTransactionTotal(
                        userId, "SAVINGS", currentMonth, currentYear);

        BigDecimal previousInvestments =
                calculateTransactionTotal(
                        userId, "INVESTMENT", previousMonth, previousYear);
        BigDecimal currentInvestments =
                calculateTransactionTotal(
                        userId, "INVESTMENT", currentMonth, currentYear);

        List<MonthlyFinancialComparison> comparisons = new ArrayList<>();

        comparisons.add(createComparison(
                "Income", previousIncome, currentIncome));

        comparisons.add(createComparison(
                "Commitments", previousCommitments, currentCommitments));

        comparisons.add(createComparison(
                "Expenses", previousExpenses, currentExpenses));

        comparisons.add(createComparison(
                "Savings", previousSavings, currentSavings));

        comparisons.add(createComparison(
                "Investments", previousInvestments, currentInvestments));

        return comparisons;
    }

    private void validateMonth(int month, int year) {
        if (month < 1 || month > 12 || year < 2020 || year > 2100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Month must be between 1 and 12 and year between 2020 and 2100");
        }
    }

    private LocalDate getStartDate(int month, int year) {
        return LocalDate.of(year, month, 1);
    }

    private LocalDate getEndDate(int month, int year) {
        LocalDate start = getStartDate(month, year);
        return start.withDayOfMonth(start.lengthOfMonth());
    }

    private BigDecimal calculateSalary(Long userId, int month, int year) {

        LocalDate start = getStartDate(month, year);
        LocalDate end = getEndDate(month, year);

        BigDecimal total = BigDecimal.ZERO;

        for (Salary salary : salaryRepository.findByUserId(userId)) {
            if (salary.getSalaryDate() != null
                    && !salary.getSalaryDate().isBefore(start)
                    && !salary.getSalaryDate().isAfter(end)
                    && salary.getAmount() != null) {
                total = total.add(salary.getAmount());
            }
        }

        return total;
    }

    private BigDecimal calculateCommitments(
            Long userId, int month, int year) {

        LocalDate start = getStartDate(month, year);
        LocalDate end = getEndDate(month, year);

        BigDecimal total = BigDecimal.ZERO;

        List<CommitmentOccurrence> occurrences =
                occurrenceRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(
                        userId, start, end);

        for (CommitmentOccurrence occurrence : occurrences) {
            if (occurrence.getAmount() != null) {
                total = total.add(occurrence.getAmount());
            }
        }

        return total;
    }

    private BigDecimal calculateExpenses(
            Long userId, int month, int year) {

        LocalDate start = getStartDate(month, year);
        LocalDate end = getEndDate(month, year);

        BigDecimal total = BigDecimal.ZERO;

        for (Expense expense : expenseRepository.findByUserId(userId)) {
            if (expense.getExpenseDate() != null
                    && !expense.getExpenseDate().isBefore(start)
                    && !expense.getExpenseDate().isAfter(end)
                    && expense.getAmount() != null) {
                total = total.add(expense.getAmount());
            }
        }

        return total;
    }

    private BigDecimal calculateTransactionTotal(
            Long userId, String category, int month, int year) {

        LocalDate start = getStartDate(month, year);
        LocalDate end = getEndDate(month, year);

        BigDecimal total = BigDecimal.ZERO;

        List<InvestmentTransaction> transactions =
                transactionRepository
                        .findByUserIdAndCategoryAndTransactionDateBetween(
                                userId, category, start, end);

        for (InvestmentTransaction transaction : transactions) {

            if (transaction.getAmount() == null
                    || transaction.getTransactionType() == null) {
                continue;
            }

            String type = transaction.getTransactionType()
                    .trim().toUpperCase(Locale.ROOT);

            if (type.equals("CONTRIBUTION")) {
                total = total.add(transaction.getAmount());
            } else if (type.equals("WITHDRAWAL")) {
                total = total.subtract(transaction.getAmount());
            }
        }

        return total;
    }

    private MonthlyFinancialComparison createComparison(
            String metric,
            BigDecimal previousAmount,
            BigDecimal currentAmount) {

        MonthlyFinancialComparison comparison =
                new MonthlyFinancialComparison();

        BigDecimal difference = currentAmount.subtract(previousAmount);
        BigDecimal percentageChange = BigDecimal.ZERO;

        if (previousAmount.compareTo(BigDecimal.ZERO) != 0) {
            percentageChange = difference
                    .multiply(BigDecimal.valueOf(100))
                    .divide(previousAmount, 2, RoundingMode.HALF_UP);
        }

        String trend;

        if (difference.compareTo(BigDecimal.ZERO) > 0) {
            trend = "INCREASED";
        } else if (difference.compareTo(BigDecimal.ZERO) < 0) {
            trend = "DECREASED";
        } else {
            trend = "UNCHANGED";
        }

        comparison.setMetricName(metric);
        comparison.setPreviousMonthAmount(previousAmount);
        comparison.setCurrentMonthAmount(currentAmount);
        comparison.setDifference(difference);
        comparison.setPercentageChange(percentageChange);
        comparison.setFinancialTrend(trend);

        return comparison;
    }
}
