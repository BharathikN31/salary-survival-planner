
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.FinancialHealthScore;
import com.salaryplanner.salary_survival_planner.dto.SalaryCyclePlan;
import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.repository.InvestmentTransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class FinancialHealthScoreService {

    private final InvestmentTransactionRepository transactionRepository;
    private final SalaryCyclePlannerService salaryCyclePlannerService;
    private final CurrentUserService currentUserService;

    public FinancialHealthScoreService(
            InvestmentTransactionRepository transactionRepository,
            SalaryCyclePlannerService salaryCyclePlannerService,
            CurrentUserService currentUserService) {

        this.transactionRepository = transactionRepository;
        this.salaryCyclePlannerService = salaryCyclePlannerService;
        this.currentUserService = currentUserService;
    }

    public FinancialHealthScore calculateHealthScore() {

        Long userId = currentUserService.getCurrentUserId();

        SalaryCyclePlan cyclePlan =
                salaryCyclePlannerService.getCurrentSalaryCyclePlan();

        BigDecimal income = zeroIfNull(cyclePlan.getSalaryAmount());
        BigDecimal expenses = zeroIfNull(cyclePlan.getTotalExpenses());
        BigDecimal commitments =
                zeroIfNull(cyclePlan.getTotalCommitments());

        BigDecimal remainingBalance =
                zeroIfNull(cyclePlan.getRemainingSpendingAllowance());

        BigDecimal actualSavings = BigDecimal.ZERO;

        LocalDate startDate = cyclePlan.getStartDate();
        LocalDate endDate = cyclePlan.getEndDate();

        if (startDate != null && endDate != null) {

            List<InvestmentTransaction> transactions =
                    transactionRepository
                            .findByUserIdAndTransactionDateBetween(
                                    userId,
                                    startDate,
                                    endDate
                            );

            for (InvestmentTransaction transaction : transactions) {

                if (transaction.getCategory() == null
                        || transaction.getTransactionType() == null
                        || transaction.getAmount() == null) {
                    continue;
                }

                String category = transaction.getCategory()
                        .trim()
                        .toUpperCase(Locale.ROOT);

                String type = transaction.getTransactionType()
                        .trim()
                        .toUpperCase(Locale.ROOT);

                // Investments are deliberately excluded from savings.
                if (!"SAVINGS".equals(category)) {
                    continue;
                }

                if ("CONTRIBUTION".equals(type)) {
                    actualSavings =
                            actualSavings.add(transaction.getAmount());

                } else if ("WITHDRAWAL".equals(type)) {
                    actualSavings =
                            actualSavings.subtract(transaction.getAmount());
                }
            }
        }

        BigDecimal expenseRatio = BigDecimal.ZERO;
        BigDecimal commitmentRatio = BigDecimal.ZERO;
        BigDecimal savingsRatio = BigDecimal.ZERO;

        int score = 0;

        if (income.compareTo(BigDecimal.ZERO) > 0) {

            expenseRatio = expenses
                    .multiply(BigDecimal.valueOf(100))
                    .divide(income, 2, RoundingMode.HALF_UP);

            commitmentRatio = commitments
                    .multiply(BigDecimal.valueOf(100))
                    .divide(income, 2, RoundingMode.HALF_UP);

            savingsRatio = actualSavings
                    .multiply(BigDecimal.valueOf(100))
                    .divide(income, 2, RoundingMode.HALF_UP);

            BigDecimal expenseScore = BigDecimal.valueOf(40)
                    .subtract(
                            expenseRatio.multiply(
                                    BigDecimal.valueOf(0.4)));

            BigDecimal commitmentScore = BigDecimal.valueOf(30)
                    .subtract(
                            commitmentRatio.multiply(
                                    BigDecimal.valueOf(0.3)));

            BigDecimal savingsScore = savingsRatio
                    .multiply(BigDecimal.valueOf(1.5));

            expenseScore = expenseScore.max(BigDecimal.ZERO);

            commitmentScore = commitmentScore.max(BigDecimal.ZERO);

            savingsScore = savingsScore
                    .max(BigDecimal.ZERO)
                    .min(BigDecimal.valueOf(30));

            score = expenseScore
                    .add(commitmentScore)
                    .add(savingsScore)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();

            score = Math.min(100, Math.max(0, score));
        }

        String category;

        if (income.compareTo(BigDecimal.ZERO) <= 0) {
            category = "NO INCOME DATA";
        } else if (score >= 80) {
            category = "EXCELLENT";
        } else if (score >= 60) {
            category = "GOOD";
        } else if (score >= 40) {
            category = "FAIR";
        } else {
            category = "POOR";
        }

        List<String> suggestions = generateSuggestions(
                income,
                expenseRatio,
                commitmentRatio,
                savingsRatio
        );

        FinancialHealthScore result = new FinancialHealthScore();

        result.setUserId(userId);
        result.setTotalIncome(income);
        result.setTotalExpenses(expenses);
        result.setTotalCommitments(commitments);
        result.setRemainingBalance(remainingBalance);
        result.setExpenseRatio(expenseRatio);
        result.setCommitmentRatio(commitmentRatio);
        result.setSavingsRatio(savingsRatio);
        result.setHealthScore(score);
        result.setHealthCategory(category);
        result.setSuggestions(suggestions);

        return result;
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private List<String> generateSuggestions(
            BigDecimal income,
            BigDecimal expenseRatio,
            BigDecimal commitmentRatio,
            BigDecimal savingsRatio) {

        List<String> suggestions = new ArrayList<>();

        if (income.compareTo(BigDecimal.ZERO) <= 0) {
            suggestions.add(
                    "Add salary information to calculate your financial health.");
            return suggestions;
        }

        if (expenseRatio.compareTo(BigDecimal.valueOf(50)) > 0) {
            suggestions.add(
                    "Your expenses are high compared to your salary. Review unnecessary spending.");
        }

        if (commitmentRatio.compareTo(BigDecimal.valueOf(40)) > 0) {
            suggestions.add(
                    "Your commitments are high compared to your salary.");
        }

        if (savingsRatio.compareTo(BigDecimal.valueOf(20)) < 0) {
            suggestions.add(
                    "Your actual savings contributions are below 20% of your salary-cycle income. Review your savings target.");
        }

        if (suggestions.isEmpty()) {
            suggestions.add(
                    "Good financial progress. Continue tracking expenses, commitments and actual savings.");
        }

        return suggestions;
    }
}
