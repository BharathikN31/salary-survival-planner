
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.SalaryCyclePlan;
import com.salaryplanner.salary_survival_planner.entity.*;
import com.salaryplanner.salary_survival_planner.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class SalaryCyclePlannerService {

    private final SalaryRepository salaryRepository;
    private final SalaryCycleRepository salaryCycleRepository;
    private final ExpenseRepository expenseRepository;
    private final CurrentUserService currentUserService;
    private final CommitmentOccurrenceService occurrenceService;

    public SalaryCyclePlannerService(
            SalaryRepository salaryRepository,
            SalaryCycleRepository salaryCycleRepository,
            ExpenseRepository expenseRepository,
            CurrentUserService currentUserService,
            CommitmentOccurrenceService occurrenceService) {

        this.salaryRepository = salaryRepository;
        this.salaryCycleRepository = salaryCycleRepository;
        this.expenseRepository = expenseRepository;
        this.currentUserService = currentUserService;
        this.occurrenceService = occurrenceService;
    }

    @Transactional
    public SalaryCyclePlan createSalaryCyclePlan(
            BigDecimal plannedSavings) {

        if (plannedSavings == null
                || plannedSavings.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Planned savings cannot be negative");
        }

        Long userId = currentUserService.getCurrentUserId();
        SalaryCycle cycle = getCurrentCycle(userId);

        if (cycle == null) {
            return emptyPlan(userId);
        }

        cycle.setPlannedSavings(plannedSavings);
        salaryCycleRepository.save(cycle);

        return buildPlan(cycle);
    }

    @Transactional
    public SalaryCyclePlan getCurrentSalaryCyclePlan() {

        Long userId = currentUserService.getCurrentUserId();
        SalaryCycle cycle = getCurrentCycle(userId);

        if (cycle == null) {
            return emptyPlan(userId);
        }

        return buildPlan(cycle);
    }

    private SalaryCycle getCurrentCycle(Long userId) {

        List<Salary> salaries =
                salaryRepository.findByUserIdOrderBySalaryDateAsc(userId);

        if (salaries.isEmpty()) {
            return null;
        }

        for (int i = 0; i < salaries.size(); i++) {

            Salary salary = salaries.get(i);

            LocalDate nextActualSalaryDate = null;

            if (i + 1 < salaries.size()) {
                nextActualSalaryDate =
                        salaries.get(i + 1).getSalaryDate();
            }

            SalaryCycle cycle = salaryCycleRepository
                    .findBySalaryIdAndUserId(salary.getId(), userId)
                    .orElseGet(SalaryCycle::new);

            cycle.setUserId(userId);
            cycle.setSalaryId(salary.getId());
            cycle.setStartDate(salary.getSalaryDate());
            cycle.setSalaryAmount(salary.getAmount());

            if (nextActualSalaryDate != null) {
                cycle.setEndDate(nextActualSalaryDate.minusDays(1));
                cycle.setNextSalaryDate(nextActualSalaryDate);
                cycle.setStatus("CLOSED");
            } else {
                cycle.setEndDate(null);
                cycle.setNextSalaryDate(
                        salary.getSalaryDate().plusMonths(1));
                cycle.setStatus("OPEN");
            }

            if (cycle.getPlannedSavings() == null) {
                cycle.setPlannedSavings(BigDecimal.ZERO);
            }

            salaryCycleRepository.save(cycle);
            occurrenceService.generateOccurrences(cycle);
        }

        LocalDate today = LocalDate.now();

        List<SalaryCycle> cycles =
                salaryCycleRepository.findByUserIdOrderByStartDateDesc(userId);

        for (SalaryCycle cycle : cycles) {

            LocalDate endDate = cycle.getEndDate();

            if (endDate == null) {
                endDate = cycle.getStartDate()
                        .plusMonths(1)
                        .minusDays(1);
            }

            if (!today.isBefore(cycle.getStartDate())
                    && !today.isAfter(endDate)) {
                return cycle;
            }
        }

        return cycles.isEmpty() ? null : cycles.get(0);
    }

    private SalaryCyclePlan buildPlan(SalaryCycle cycle) {

        Long userId = currentUserService.getCurrentUserId();

        occurrenceService.generateOccurrences(cycle);

        List<CommitmentOccurrence> occurrences =
                occurrenceService.getOccurrencesForCycle(cycle.getId());

        BigDecimal totalCommitments = occurrences.stream()
                .map(CommitmentOccurrence::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate startDate = cycle.getStartDate();
        LocalDate endDate = cycle.getEndDate();

        if (endDate == null) {
            endDate = startDate.plusMonths(1).minusDays(1);
        }

        BigDecimal totalExpenses = expenseRepository
                .findByUserIdAndExpenseDateBetween(
                        userId, startDate, endDate)
                .stream()
                .map(Expense::getAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal plannedSavings = cycle.getPlannedSavings() == null
                ? BigDecimal.ZERO
                : cycle.getPlannedSavings();

        BigDecimal availableForExpenses = cycle.getSalaryAmount()
                .subtract(plannedSavings)
                .subtract(totalCommitments)
                .max(BigDecimal.ZERO);

        // Remaining allowance is never negative.
        BigDecimal remainingAllowance = availableForExpenses
                .subtract(totalExpenses)
                .max(BigDecimal.ZERO);

        // Overspending is shown separately as a positive amount.
        BigDecimal overspendingAmount = totalExpenses
                .subtract(availableForExpenses)
                .max(BigDecimal.ZERO);

        LocalDate today = LocalDate.now();

        long daysInCycle = ChronoUnit.DAYS.between(
                startDate, endDate.plusDays(1));

        long daysRemaining;

        if (today.isAfter(endDate)) {
            daysRemaining = 0;
        } else if (today.isBefore(startDate)) {
            daysRemaining = daysInCycle;
        } else {
            daysRemaining = ChronoUnit.DAYS.between(
                    today, endDate.plusDays(1));
        }

        BigDecimal dailyLimit = BigDecimal.ZERO;

        if (daysRemaining > 0) {
            dailyLimit = remainingAllowance.divide(
                    BigDecimal.valueOf(daysRemaining),
                    2,
                    RoundingMode.DOWN);
        }

        SalaryCyclePlan plan = new SalaryCyclePlan();

        plan.setUserId(userId);
        plan.setSalaryCycleId(cycle.getId());
        plan.setSalaryAmount(cycle.getSalaryAmount());
        plan.setStartDate(startDate);
        plan.setEndDate(endDate);
        plan.setNextSalaryDate(cycle.getNextSalaryDate());
        plan.setTotalCommitments(totalCommitments);
        plan.setPlannedSavings(plannedSavings);
        plan.setAvailableForExpenses(availableForExpenses);
        plan.setTotalExpenses(totalExpenses);
        plan.setRemainingSpendingAllowance(remainingAllowance);
        plan.setOverspendingAmount(overspendingAmount);
        plan.setDailySpendingLimit(dailyLimit);
        plan.setDaysInSalaryCycle(daysInCycle);
        plan.setDaysRemaining(daysRemaining);
        plan.setStatus(cycle.getStatus());

        return plan;
    }

    /*
     * Calculates the daily limit as it stood at the beginning
     * of the selected date. Expenses recorded on later dates
     * are not used in this historical calculation.
     */
    @Transactional
    public BigDecimal getDailySpendingLimitForDate(
            LocalDate spendingDate) {

        if (spendingDate == null) {
            throw new IllegalArgumentException(
                    "Spending date is required");
        }

        Long userId = currentUserService.getCurrentUserId();

        List<Salary> salaries =
                salaryRepository.findByUserIdOrderBySalaryDateAsc(userId);

        Salary selectedSalary = null;
        Salary nextSalary = null;

        for (int i = 0; i < salaries.size(); i++) {

            Salary salary = salaries.get(i);

            if (!salary.getSalaryDate().isAfter(spendingDate)) {
                selectedSalary = salary;
                nextSalary = i + 1 < salaries.size()
                        ? salaries.get(i + 1)
                        : null;
            } else {
                break;
            }
        }

        if (selectedSalary == null) {
            return BigDecimal.ZERO;
        }

        LocalDate cycleStart = selectedSalary.getSalaryDate();

        LocalDate cycleEnd = nextSalary != null
                ? nextSalary.getSalaryDate().minusDays(1)
                : cycleStart.plusMonths(1).minusDays(1);

        if (spendingDate.isAfter(cycleEnd)) {
            return BigDecimal.ZERO;
        }

        SalaryCycle cycle = salaryCycleRepository
                .findBySalaryIdAndUserId(
                        selectedSalary.getId(), userId)
                .orElseGet(SalaryCycle::new);

        cycle.setUserId(userId);
        cycle.setSalaryId(selectedSalary.getId());
        cycle.setStartDate(cycleStart);
        cycle.setSalaryAmount(selectedSalary.getAmount());

        if (nextSalary != null) {
            cycle.setEndDate(cycleEnd);
            cycle.setNextSalaryDate(nextSalary.getSalaryDate());
            cycle.setStatus("CLOSED");
        } else {
            cycle.setEndDate(null);
            cycle.setNextSalaryDate(cycleStart.plusMonths(1));
            cycle.setStatus("OPEN");
        }

        if (cycle.getPlannedSavings() == null) {
            cycle.setPlannedSavings(BigDecimal.ZERO);
        }

        cycle = salaryCycleRepository.save(cycle);

        occurrenceService.generateOccurrences(cycle);

        BigDecimal commitments =
                occurrenceService.getOccurrencesForCycle(cycle.getId())
                        .stream()
                        .map(CommitmentOccurrence::getAmount)
                        .filter(java.util.Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal plannedSavings = cycle.getPlannedSavings() == null
                ? BigDecimal.ZERO
                : cycle.getPlannedSavings();

        BigDecimal available = cycle.getSalaryAmount()
                .subtract(plannedSavings)
                .subtract(commitments)
                .max(BigDecimal.ZERO);

        BigDecimal expensesBeforeDate = BigDecimal.ZERO;
        LocalDate previousDate = spendingDate.minusDays(1);

        if (!previousDate.isBefore(cycleStart)) {
            expensesBeforeDate = expenseRepository
                    .findByUserIdAndExpenseDateBetween(
                            userId, cycleStart, previousDate)
                    .stream()
                    .map(Expense::getAmount)
                    .filter(java.util.Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        long daysRemaining = ChronoUnit.DAYS.between(
                spendingDate, cycleEnd.plusDays(1));

        if (daysRemaining <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal remainingBeforeDate = available
                .subtract(expensesBeforeDate)
                .max(BigDecimal.ZERO);

        return remainingBeforeDate.divide(
                BigDecimal.valueOf(daysRemaining),
                2,
                RoundingMode.DOWN);
    }

    private SalaryCyclePlan emptyPlan(Long userId) {

        SalaryCyclePlan plan = new SalaryCyclePlan();

        plan.setUserId(userId);
        plan.setSalaryAmount(BigDecimal.ZERO);
        plan.setTotalCommitments(BigDecimal.ZERO);
        plan.setPlannedSavings(BigDecimal.ZERO);
        plan.setAvailableForExpenses(BigDecimal.ZERO);
        plan.setTotalExpenses(BigDecimal.ZERO);
        plan.setRemainingSpendingAllowance(BigDecimal.ZERO);
        plan.setOverspendingAmount(BigDecimal.ZERO);
        plan.setDailySpendingLimit(BigDecimal.ZERO);
        plan.setDaysInSalaryCycle(0L);
        plan.setDaysRemaining(0L);
        plan.setStatus("NO_SALARY");

        return plan;
    }
}
