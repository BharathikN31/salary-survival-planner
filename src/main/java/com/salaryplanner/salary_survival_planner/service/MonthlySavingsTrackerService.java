
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.MonthlySavingsSummary;
import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.entity.MonthlySavingsTarget;
import com.salaryplanner.salary_survival_planner.repository.InvestmentTransactionRepository;
import com.salaryplanner.salary_survival_planner.repository.MonthlySavingsTargetRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class MonthlySavingsTrackerService {

    @Autowired
    private MonthlySavingsTargetRepository targetRepository;

    @Autowired
    private InvestmentTransactionRepository transactionRepository;

    @Autowired
    private CurrentUserService currentUserService;

    public MonthlySavingsTarget saveTarget(MonthlySavingsTarget target) {

        Long userId = currentUserService.getCurrentUserId();
        target.setUserId(userId);

        Optional<MonthlySavingsTarget> existingTarget =
                targetRepository.findByUserIdAndTargetYearAndTargetMonth(
                        userId,
                        target.getTargetYear(),
                        target.getTargetMonth());

        if (existingTarget.isPresent()) {
            MonthlySavingsTarget savedTarget = existingTarget.get();
            savedTarget.setTargetAmount(target.getTargetAmount());
            return targetRepository.save(savedTarget);
        }

        target.setId(null);
        return targetRepository.save(target);
    }

    public MonthlySavingsSummary getMonthlySavingsSummary(
            int year, int month) {

        Long userId = currentUserService.getCurrentUserId();

        if (year < 2020 || year > 2100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Year must be between 2020 and 2100");
        }

        if (month < 1 || month > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Month must be between 1 and 12");
        }

        MonthlySavingsSummary summary = new MonthlySavingsSummary();
        summary.setUserId(userId);
        summary.setYear(year);
        summary.setMonth(month);

        BigDecimal targetAmount = BigDecimal.ZERO;
        BigDecimal totalContributions = BigDecimal.ZERO;
        BigDecimal totalWithdrawals = BigDecimal.ZERO;

        Optional<MonthlySavingsTarget> target =
                targetRepository.findByUserIdAndTargetYearAndTargetMonth(
                        userId, year, month);

        if (target.isPresent() && target.get().getTargetAmount() != null) {
            targetAmount = target.get().getTargetAmount();
        }

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate =
                startDate.withDayOfMonth(startDate.lengthOfMonth());

        List<InvestmentTransaction> transactions =
                transactionRepository.findByUserIdAndCategoryAndTransactionDateBetween(
                        userId, "SAVINGS", startDate, endDate);

        for (InvestmentTransaction transaction : transactions) {

            if (transaction.getAmount() == null
                    || transaction.getTransactionType() == null) {
                continue;
            }

            String type = transaction.getTransactionType()
                    .trim().toUpperCase(Locale.ROOT);

            if (type.equals("CONTRIBUTION")) {
                totalContributions =
                        totalContributions.add(transaction.getAmount());
            } else if (type.equals("WITHDRAWAL")) {
                totalWithdrawals =
                        totalWithdrawals.add(transaction.getAmount());
            }
        }

        BigDecimal netSavings =
                totalContributions.subtract(totalWithdrawals);

        BigDecimal remainingAmount =
                targetAmount.subtract(netSavings).max(BigDecimal.ZERO);

        BigDecimal completionPercentage = BigDecimal.ZERO;

        if (targetAmount.compareTo(BigDecimal.ZERO) > 0) {
            completionPercentage = netSavings
                    .multiply(BigDecimal.valueOf(100))
                    .divide(targetAmount, 2, RoundingMode.HALF_UP)
                    .max(BigDecimal.ZERO)
                    .min(BigDecimal.valueOf(100));
        }

        String status;

        if (targetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            status = "TARGET NOT SET";
        } else if (netSavings.compareTo(targetAmount) >= 0) {
            status = "TARGET ACHIEVED";
        } else {
            status = "IN PROGRESS";
        }

        summary.setTargetAmount(targetAmount);
        summary.setTotalContributions(totalContributions);
        summary.setTotalWithdrawals(totalWithdrawals);
        summary.setNetSavings(netSavings);
        summary.setRemainingAmount(remainingAmount);
        summary.setCompletionPercentage(completionPercentage);
        summary.setStatus(status);

        return summary;
    }
}
