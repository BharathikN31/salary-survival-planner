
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

    public InvestmentTransactionService(
            InvestmentTransactionRepository transactionRepository,
            SavingsGoalRepository savingsGoalRepository,
            CurrentUserService currentUserService) {

        this.transactionRepository = transactionRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public InvestmentTransaction addTransaction(
            InvestmentTransaction transaction) {

        Long userId = currentUserService.getCurrentUserId();

        SavingsGoal savingsGoal = savingsGoalRepository
                .findByIdAndUserId(transaction.getSavingsGoalId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Savings goal not found with ID: "
                                + transaction.getSavingsGoalId()));

        // Normalize transaction type
        String type = transaction.getTransactionType()
                .trim()
                .toUpperCase(Locale.ROOT);

        transaction.setTransactionType(type);

        // Ensure POST creates a new transaction
        transaction.setId(null);
        transaction.setUserId(userId);

        BigDecimal currentInvested = savingsGoal.getInvestedAmount() == null
                ? BigDecimal.ZERO
                : savingsGoal.getInvestedAmount();

        BigDecimal amount = transaction.getAmount();

        if ("CONTRIBUTION".equals(type)) {

            BigDecimal newInvested = currentInvested.add(amount);

            if (savingsGoal.getTotalAmount() != null
                    && newInvested.compareTo(savingsGoal.getTotalAmount()) > 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Contribution exceeds the remaining savings goal amount"
                );
            }

            savingsGoal.setInvestedAmount(newInvested);

        } else if ("WITHDRAWAL".equals(type)) {

            if (amount.compareTo(currentInvested) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Withdrawal cannot exceed the current invested amount"
                );
            }

            savingsGoal.setInvestedAmount(currentInvested.subtract(amount));

        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction type must be CONTRIBUTION or WITHDRAWAL"
            );
        }

        // Save both changes within the same database transaction
        savingsGoalRepository.save(savingsGoal);

        return transactionRepository.save(transaction);
    }

    public List<InvestmentTransaction> getUserTransactions() {

        Long userId = currentUserService.getCurrentUserId();

        return transactionRepository.findByUserId(userId);
    }

    public List<InvestmentTransaction> getGoalTransactions(
            Long savingsGoalId) {

        Long userId = currentUserService.getCurrentUserId();

        // Verify that the goal belongs to the logged-in user
        savingsGoalRepository.findByIdAndUserId(savingsGoalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Savings goal not found with ID: " + savingsGoalId));

        return transactionRepository
                .findBySavingsGoalIdAndUserId(savingsGoalId, userId);
    }

    public List<InvestmentTransaction> getMonthlyTransactions(
            int year, int month) {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate startDate = LocalDate.of(year, month, 1);

        LocalDate endDate = startDate.withDayOfMonth(
                startDate.lengthOfMonth());

        return transactionRepository
                .findByUserIdAndTransactionDateBetween(
                        userId, startDate, endDate);
    }

    @Transactional
    public void deleteTransaction(Long transactionId) {

        Long userId = currentUserService.getCurrentUserId();

        InvestmentTransaction existingTransaction =
                transactionRepository.findByIdAndUserId(
                                transactionId, userId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Investment transaction not found with ID: "
                                        + transactionId));

        SavingsGoal savingsGoal = savingsGoalRepository
                .findByIdAndUserId(
                        existingTransaction.getSavingsGoalId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Savings goal not found with ID: "
                                + existingTransaction.getSavingsGoalId()));

        BigDecimal currentInvested = savingsGoal.getInvestedAmount() == null
                ? BigDecimal.ZERO
                : savingsGoal.getInvestedAmount();

        BigDecimal amount = existingTransaction.getAmount();

        // Reverse the financial effect of the deleted transaction
        if ("CONTRIBUTION".equalsIgnoreCase(
                existingTransaction.getTransactionType())) {

            if (amount.compareTo(currentInvested) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot delete this contribution because the current invested amount is insufficient"
                );
            }

            savingsGoal.setInvestedAmount(currentInvested.subtract(amount));

        } else if ("WITHDRAWAL".equalsIgnoreCase(
                existingTransaction.getTransactionType())) {

            savingsGoal.setInvestedAmount(currentInvested.add(amount));
        }

        savingsGoalRepository.save(savingsGoal);
        transactionRepository.delete(existingTransaction);
    }
}
