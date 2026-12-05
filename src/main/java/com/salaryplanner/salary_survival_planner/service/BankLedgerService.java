
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.BankAccount;
import com.salaryplanner.salary_survival_planner.entity.BankTransaction;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.BankAccountRepository;
import com.salaryplanner.salary_survival_planner.repository.BankTransactionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

@Service
public class BankLedgerService {

    private final BankAccountRepository bankAccountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final CurrentUserService currentUserService;

    public BankLedgerService(
            BankAccountRepository bankAccountRepository,
            BankTransactionRepository bankTransactionRepository,
            CurrentUserService currentUserService) {

        this.bankAccountRepository = bankAccountRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public BankTransaction recordCredit(
            Long bankAccountId,
            BigDecimal amount,
            LocalDate transactionDate,
            String sourceType,
            Long sourceId,
            String description) {

        return recordMovement(
                bankAccountId,
                amount,
                transactionDate,
                sourceType,
                sourceId,
                description,
                "CREDIT"
        );
    }

    @Transactional
    public BankTransaction recordDebit(
            Long bankAccountId,
            BigDecimal amount,
            LocalDate transactionDate,
            String sourceType,
            Long sourceId,
            String description) {

        return recordMovement(
                bankAccountId,
                amount,
                transactionDate,
                sourceType,
                sourceId,
                description,
                "DEBIT"
        );
    }

    private BankTransaction recordMovement(
            Long bankAccountId,
            BigDecimal amount,
            LocalDate transactionDate,
            String sourceType,
            Long sourceId,
            String description,
            String transactionType) {

        Long userId = currentUserService.getCurrentUserId();

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Transaction amount must be greater than zero"
            );
        }

        if (bankAccountId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Bank account is required"
            );
        }

        BankAccount account = bankAccountRepository
                .findByIdAndUserIdForUpdate(bankAccountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bank account not found"
                ));

        BigDecimal currentBalance = account.getCurrentBalance();

        if (currentBalance == null) {
            currentBalance = BigDecimal.ZERO;
        }

        if ("DEBIT".equals(transactionType)) {

            if (currentBalance.compareTo(amount) < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient bank account balance"
                );
            }

            account.setCurrentBalance(currentBalance.subtract(amount));

        } else {

            account.setCurrentBalance(currentBalance.add(amount));
        }

        bankAccountRepository.save(account);

        BankTransaction transaction = new BankTransaction();

        transaction.setUserId(userId);
        transaction.setBankAccountId(bankAccountId);
        transaction.setTransactionType(transactionType);
        transaction.setAmount(amount);
        transaction.setTransactionDate(transactionDate);
        transaction.setSourceType(
                sourceType.toUpperCase(Locale.ROOT)
        );
        transaction.setSourceId(sourceId);
        transaction.setDescription(description);

        return bankTransactionRepository.save(transaction);
    }

    @Transactional
    public void reverseSourceMovement(
            String sourceType,
            Long sourceId) {

        Long userId = currentUserService.getCurrentUserId();

        BankTransaction original = bankTransactionRepository
                .findFirstByUserIdAndSourceTypeAndSourceIdAndReversesTransactionIdIsNull(
                        userId,
                        sourceType.toUpperCase(Locale.ROOT),
                        sourceId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Original bank transaction not found"
                ));

        if (bankTransactionRepository.existsByReversesTransactionId(
                original.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bank transaction has already been reversed"
            );
        }

        String reverseType =
                "CREDIT".equalsIgnoreCase(original.getTransactionType())
                        ? "DEBIT"
                        : "CREDIT";

        BankTransaction reversal = recordMovement(
                original.getBankAccountId(),
                original.getAmount(),
                LocalDate.now(),
                "REVERSAL",
                original.getId(),
                "Reversal of bank transaction " + original.getId(),
                reverseType
        );

        reversal.setReversesTransactionId(original.getId());

        bankTransactionRepository.save(reversal);
    }

    public java.util.List<BankTransaction> getBankTransactions() {

        Long userId = currentUserService.getCurrentUserId();

        return bankTransactionRepository
                .findByUserIdOrderByTransactionDateDesc(userId);
    }
}
