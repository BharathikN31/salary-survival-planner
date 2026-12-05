package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.MonthlyFinancialReport;
import com.salaryplanner.salary_survival_planner.entity.*;
import com.salaryplanner.salary_survival_planner.repository.*;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class MonthlyFinancialReportService {

    private final SalaryRepository salaryRepository;
    private final ExpenseRepository expenseRepository;
    private final BudgetRepository budgetRepository;
    private final InvestmentTransactionRepository transactionRepository;
    private final CommitmentOccurrenceRepository occurrenceRepository;
    private final CurrentUserService currentUserService;

    public MonthlyFinancialReportService(
            SalaryRepository salaryRepository,
            ExpenseRepository expenseRepository,
            BudgetRepository budgetRepository,
            InvestmentTransactionRepository transactionRepository,
            CommitmentOccurrenceRepository occurrenceRepository,
            CurrentUserService currentUserService) {

        this.salaryRepository = salaryRepository;
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.occurrenceRepository = occurrenceRepository;
        this.currentUserService = currentUserService;
    }

    public MonthlyFinancialReport generateMonthlyReport(
            int month,
            int year) {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(
                startDate.lengthOfMonth()
        );

        BigDecimal income = salaryRepository
                .findByUserIdAndSalaryDateBetween(
                        userId,
                        startDate,
                        endDate
                )
                .stream()
                .map(Salary::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal expenses = expenseRepository
                .findByUserIdAndExpenseDateBetween(
                        userId,
                        startDate,
                        endDate
                )
                .stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal commitments = occurrenceRepository
                .findByUserIdAndDueDateBetweenOrderByDueDateAsc(
                        userId,
                        startDate,
                        endDate
                )
                .stream()
                .map(CommitmentOccurrence::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<InvestmentTransaction> transactions =
                transactionRepository
                        .findByUserIdAndTransactionDateBetween(
                                userId,
                                startDate,
                                endDate
                        );

        BigDecimal savings = calculateNet(
                transactions,
                "SAVINGS"
        );

        BigDecimal investments = calculateNet(
                transactions,
                "INVESTMENT"
        );

        BigDecimal budgetAllocated = budgetRepository
                .findByUserId(userId)
                .stream()
                .map(Budget::getMonthlyLimit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingBalance = income
                .subtract(commitments)
                .subtract(expenses)
                .subtract(savings)
                .subtract(investments);

        BigDecimal budgetUtilization = BigDecimal.ZERO;

        if (budgetAllocated.compareTo(BigDecimal.ZERO) > 0) {
            budgetUtilization = expenses
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            budgetAllocated,
                            2,
                            RoundingMode.HALF_UP
                    );
        }

        MonthlyFinancialReport report =
                new MonthlyFinancialReport();

        report.setUserId(userId);
        report.setMonth(month);
        report.setYear(year);
        report.setTotalIncome(income);
        report.setTotalCommitments(commitments);
        report.setTotalExpenses(expenses);
        report.setTotalSavings(savings);
        report.setTotalInvestments(investments);
        report.setTotalInvested(investments);
        report.setTotalBudgetAllocated(budgetAllocated);
        report.setRemainingBalance(remainingBalance);
        report.setBudgetUtilizationPercentage(budgetUtilization);

        return report;
    }

    private BigDecimal calculateNet(
            List<InvestmentTransaction> transactions,
            String category) {

        BigDecimal contributions = transactions.stream()
                .filter(t -> category.equalsIgnoreCase(t.getCategory()))
                .filter(t -> "CONTRIBUTION".equalsIgnoreCase(
                        t.getTransactionType()))
                .map(InvestmentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal withdrawals = transactions.stream()
                .filter(t -> category.equalsIgnoreCase(t.getCategory()))
                .filter(t -> "WITHDRAWAL".equalsIgnoreCase(
                        t.getTransactionType()))
                .map(InvestmentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return contributions.subtract(withdrawals);
    }
}