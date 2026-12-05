package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.FinancialSummary;
import com.salaryplanner.salary_survival_planner.dto.SalaryCyclePlan;
import com.salaryplanner.salary_survival_planner.entity.*;
import com.salaryplanner.salary_survival_planner.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class FinancialSummaryService {

    private final SalaryRepository salaryRepository;
    private final BudgetRepository budgetRepository;
    private final InvestmentTransactionRepository transactionRepository;
    private final CurrentUserService currentUserService;
    private final SalaryCyclePlannerService salaryCyclePlannerService;

    public FinancialSummaryService(
            SalaryRepository salaryRepository,
            BudgetRepository budgetRepository,
            InvestmentTransactionRepository transactionRepository,
            CurrentUserService currentUserService,
            SalaryCyclePlannerService salaryCyclePlannerService) {

        this.salaryRepository = salaryRepository;
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.currentUserService = currentUserService;
        this.salaryCyclePlannerService = salaryCyclePlannerService;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal calculateTotalSalary(Long userId) {

        return salaryRepository.findByUserId(userId)
                .stream()
                .map(Salary::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateTotalBudgetAllocated(Long userId) {

        return budgetRepository.findByUserId(userId)
                .stream()
                .map(Budget::getMonthlyLimit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateTotalSavings(Long userId) {
        return calculateNetTransactionTotal(userId, "SAVINGS");
    }

    public BigDecimal calculateTotalInvestments(Long userId) {
        return calculateNetTransactionTotal(userId, "INVESTMENT");
    }

    private BigDecimal calculateNetTransactionTotal(
            Long userId,
            String category) {

        List<InvestmentTransaction> transactions =
                transactionRepository.findByUserIdAndCategory(
                        userId,
                        category
                );

        BigDecimal contributions = transactions.stream()
                .filter(t -> "CONTRIBUTION".equalsIgnoreCase(
                        t.getTransactionType()))
                .map(InvestmentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal withdrawals = transactions.stream()
                .filter(t -> "WITHDRAWAL".equalsIgnoreCase(
                        t.getTransactionType()))
                .map(InvestmentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return contributions.subtract(withdrawals);
    }

    public BigDecimal calculateTotalInvested(Long userId) {
        return calculateTotalInvestments(userId);
    }

    public BigDecimal calculateTotalCommitments(Long userId) {

        return salaryCyclePlannerService
                .getCurrentSalaryCyclePlan()
                .getTotalCommitments();
    }

    public BigDecimal calculateTotalExpenses(Long userId) {

        return salaryCyclePlannerService
                .getCurrentSalaryCyclePlan()
                .getTotalExpenses();
    }

    public BigDecimal calculateRemainingBalance(Long userId) {

        return zeroIfNull(
                salaryCyclePlannerService
                        .getCurrentSalaryCyclePlan()
                        .getRemainingSpendingAllowance()
        );
    }

    public BigDecimal calculateSafeDailyLimit(Long userId) {

        return zeroIfNull(
                salaryCyclePlannerService
                        .getCurrentSalaryCyclePlan()
                        .getDailySpendingLimit()
        );
    }

    public Long calculateDaysUntilSalary(Long userId) {

        Salary latestSalary = salaryRepository
                .findFirstByUserIdOrderBySalaryDateDesc(userId)
                .orElse(null);

        if (latestSalary == null) {
            return null;
        }

        SalaryCyclePlan plan =
                salaryCyclePlannerService.getCurrentSalaryCyclePlan();

        if (plan.getNextSalaryDate() == null) {
            return null;
        }

        long days = ChronoUnit.DAYS.between(
                java.time.LocalDate.now(),
                plan.getNextSalaryDate()
        );

        return Math.max(days, 0);
    }

    public FinancialSummary getFinancialSummary() {

        Long userId = currentUserService.getCurrentUserId();

        SalaryCyclePlan cyclePlan =
                salaryCyclePlannerService.getCurrentSalaryCyclePlan();

        FinancialSummary summary = new FinancialSummary();

        summary.setUserId(userId);
        summary.setTotalSalary(calculateTotalSalary(userId));
        summary.setTotalCommitments(cyclePlan.getTotalCommitments());
        summary.setTotalExpenses(cyclePlan.getTotalExpenses());
        summary.setTotalBudgetAllocated(
                calculateTotalBudgetAllocated(userId)
        );

        BigDecimal savings = calculateTotalSavings(userId);
        BigDecimal investments = calculateTotalInvestments(userId);

        summary.setTotalSavings(savings);
        summary.setTotalInvestments(investments);
        summary.setTotalInvested(investments);

        summary.setRemainingBalance(
                cyclePlan.getRemainingSpendingAllowance()
        );

        summary.setSafeDailyLimit(
                cyclePlan.getDailySpendingLimit()
        );

        summary.setDaysUntilSalary(
                calculateDaysUntilSalary(userId)
        );

        return summary;
    }
}