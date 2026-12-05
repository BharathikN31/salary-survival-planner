
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.entity.SavingsGoal;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.InvestmentTransactionRepository;
import com.salaryplanner.salary_survival_planner.repository.SavingsGoalRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class InvestmentTransactionService {

    private final InvestmentTransactionRepository transactionRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final CurrentUserService currentUserService;
    private final BankLedgerService bankLedgerService;

    public InvestmentTransactionService(
            InvestmentTransactionRepository transactionRepository,
            SavingsGoalRepository savingsGoalRepository,
            CurrentUserService currentUserService,
            BankLedgerService bankLedgerService) {

        this.transactionRepository = transactionRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.currentUserService = currentUserService;
        this.bankLedgerService = bankLedgerService;
    }

    @Transactional
    public InvestmentTransaction addTransaction(
            InvestmentTransaction transaction) {

        Long userId = currentUserService.getCurrentUserId();

        String category = normalize(transaction.getCategory());
        String type = normalize(transaction.getTransactionType());

        if (!category.equals("SAVINGS")
                && !category.equals("INVESTMENT")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category must be SAVINGS or INVESTMENT"
            );
        }

        if (!type.equals("CONTRIBUTION")
                && !type.equals("WITHDRAWAL")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction type must be CONTRIBUTION or WITHDRAWAL"
            );
        }

        if (transaction.getBankAccountId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a bank account"
            );
        }

        SavingsGoal goal = null;

        if (transaction.getSavingsGoalId() != null) {

            if (!"INVESTMENT".equals(category)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Savings goals can only be linked to investment transactions"
                );
            }

            goal = savingsGoalRepository
                    .findByIdAndUserId(
                            transaction.getSavingsGoalId(),
                            userId
                    )
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Savings goal not found"
                    ));
        }

        transaction.setId(null);
        transaction.setUserId(userId);
        transaction.setCategory(category);
        transaction.setTransactionType(type);

        if (goal != null) {
            updateGoalAmount(goal, transaction.getAmount(), type);
            savingsGoalRepository.save(goal);
        }

        InvestmentTransaction saved =
                transactionRepository.save(transaction);

        if ("CONTRIBUTION".equals(type)) {
            bankLedgerService.recordDebit(
                    saved.getBankAccountId(),
                    saved.getAmount(),
                    saved.getTransactionDate(),
                    category,
                    saved.getId(),
                    saved.getDescription()
            );
        } else {
            bankLedgerService.recordCredit(
                    saved.getBankAccountId(),
                    saved.getAmount(),
                    saved.getTransactionDate(),
                    category,
                    saved.getId(),
                    saved.getDescription()
            );
        }

        return saved;
    }

    private void updateGoalAmount(
            SavingsGoal goal,
            BigDecimal amount,
            String type) {

        BigDecimal current = goal.getInvestedAmount() == null
                ? BigDecimal.ZERO
                : goal.getInvestedAmount();

        if ("CONTRIBUTION".equals(type)) {

            BigDecimal updated = current.add(amount);

            if (goal.getTotalAmount() != null
                    && updated.compareTo(goal.getTotalAmount()) > 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Contribution exceeds remaining goal amount"
                );
            }

            goal.setInvestedAmount(updated);

        } else {

            if (amount.compareTo(current) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Withdrawal exceeds the goal's invested amount"
                );
            }

            goal.setInvestedAmount(current.subtract(amount));
        }
    }

    private String normalize(String value) {

        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }

    public List<InvestmentTransaction> getUserTransactions() {

        Long userId = currentUserService.getCurrentUserId();

        return transactionRepository.findByUserId(userId);
    }

    public List<InvestmentTransaction> getGoalTransactions(
            Long savingsGoalId) {

        Long userId = currentUserService.getCurrentUserId();

        savingsGoalRepository.findByIdAndUserId(savingsGoalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Savings goal not found"
                ));

        return transactionRepository
                .findBySavingsGoalIdAndUserId(savingsGoalId, userId);
    }

    public List<InvestmentTransaction> getMonthlyTransactions(
            int year,
            int month) {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.withDayOfMonth(
                startDate.lengthOfMonth()
        );

        return transactionRepository
                .findByUserIdAndTransactionDateBetween(
                        userId,
                        startDate,
                        endDate
                );
    }

    @Transactional
    public InvestmentTransaction classifyHistoricalTransaction(
            Long transactionId,
            String category) {

        Long userId = currentUserService.getCurrentUserId();

        InvestmentTransaction existing = transactionRepository
                .findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found"
                ));

        if (existing.getCategory() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transaction has already been classified"
            );
        }

        String normalized = normalize(category);

        if (!normalized.equals("SAVINGS")
                && !normalized.equals("INVESTMENT")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category must be SAVINGS or INVESTMENT"
            );
        }

        existing.setCategory(normalized);

        // Classification does not replay bank or goal effects.
        return transactionRepository.save(existing);
    }

    @Transactional
    public void deleteTransaction(Long transactionId) {

        Long userId = currentUserService.getCurrentUserId();

        InvestmentTransaction existing = transactionRepository
                .findByIdAndUserId(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Investment transaction not found"
                ));

        bankLedgerService.reverseSourceMovement(
                existing.getCategory(),
                existing.getId()
        );

        if (existing.getSavingsGoalId() != null) {

            SavingsGoal goal = savingsGoalRepository
                    .findByIdAndUserId(
                            existing.getSavingsGoalId(),
                            userId
                    )
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Savings goal not found"
                    ));

            String type = existing.getTransactionType();

            BigDecimal current = goal.getInvestedAmount() == null
                    ? BigDecimal.ZERO
                    : goal.getInvestedAmount();

            if ("CONTRIBUTION".equalsIgnoreCase(type)) {

                if (current.compareTo(existing.getAmount()) < 0) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Cannot reverse this goal contribution"
                    );
                }

                goal.setInvestedAmount(
                        current.subtract(existing.getAmount())
                );

            } else {
                goal.setInvestedAmount(
                        current.add(existing.getAmount())
                );
            }

            savingsGoalRepository.save(goal);
        }

        transactionRepository.delete(existing);
    }
}
