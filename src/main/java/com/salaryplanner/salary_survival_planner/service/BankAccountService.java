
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
import java.util.List;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final BankLedgerService bankLedgerService;
    private final CurrentUserService currentUserService;

    public BankAccountService(
            BankAccountRepository bankAccountRepository,
            BankTransactionRepository bankTransactionRepository,
            BankLedgerService bankLedgerService,
            CurrentUserService currentUserService) {

        this.bankAccountRepository = bankAccountRepository;
        this.bankTransactionRepository = bankTransactionRepository;
        this.bankLedgerService = bankLedgerService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public BankAccount addAccount(BankAccount bankAccount) {

        Long userId = currentUserService.getCurrentUserId();

        bankAccount.setId(null);
        bankAccount.setUserId(userId);

        if (bankAccount.getCurrentBalance() == null
                || bankAccount.getCurrentBalance()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Opening balance cannot be negative"
            );
        }

        BankAccount savedAccount =
                bankAccountRepository.save(bankAccount);

        if (savedAccount.getCurrentBalance()
                .compareTo(BigDecimal.ZERO) > 0) {

            BankTransaction opening = new BankTransaction();

            opening.setUserId(userId);
            opening.setBankAccountId(savedAccount.getId());
            opening.setTransactionType("CREDIT");
            opening.setAmount(savedAccount.getCurrentBalance());
            opening.setTransactionDate(LocalDate.now());
            opening.setSourceType("OPENING_BALANCE");
            opening.setSourceId(savedAccount.getId());
            opening.setDescription("Initial bank account balance");

            bankTransactionRepository.save(opening);
        }

        return savedAccount;
    }

    public List<BankAccount> getAccountsByUserId() {

        Long userId = currentUserService.getCurrentUserId();

        return bankAccountRepository.findByUserId(userId);
    }

    public BankAccount getAccountById(Long accountId) {

        Long userId = currentUserService.getCurrentUserId();

        return bankAccountRepository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bank account not found with ID: " + accountId
                ));
    }

    @Transactional
    public BankAccount updateBalance(
            Long accountId,
            BigDecimal targetBalance) {

        Long userId = currentUserService.getCurrentUserId();

        if (targetBalance == null
                || targetBalance.compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Balance cannot be negative"
            );
        }

        BankAccount account = bankAccountRepository
                .findByIdAndUserIdForUpdate(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bank account not found"
                ));

        BigDecimal currentBalance = account.getCurrentBalance() == null
                ? BigDecimal.ZERO
                : account.getCurrentBalance();

        BigDecimal difference = targetBalance.subtract(currentBalance);

        if (difference.compareTo(BigDecimal.ZERO) > 0) {

            bankLedgerService.recordCredit(
                    accountId,
                    difference,
                    LocalDate.now(),
                    "BALANCE_ADJUSTMENT",
                    null,
                    "Manual bank balance increase"
            );

        } else if (difference.compareTo(BigDecimal.ZERO) < 0) {

            bankLedgerService.recordDebit(
                    accountId,
                    difference.abs(),
                    LocalDate.now(),
                    "BALANCE_ADJUSTMENT",
                    null,
                    "Manual bank balance decrease"
            );
        }

        return bankAccountRepository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bank account not found"
                ));
    }

    public BigDecimal getTotalBalance() {

        return getAccountsByUserId()
                .stream()
                .map(BankAccount::getCurrentBalance)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void deleteAccount(Long accountId) {

        BankAccount account = getAccountById(accountId);

        boolean hasTransactions =
                !bankTransactionRepository
                        .findByBankAccountIdAndUserIdOrderByTransactionDateDesc(
                                accountId,
                                account.getUserId()
                        )
                        .isEmpty();

        if (hasTransactions) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete an account with transaction history"
            );
        }

        bankAccountRepository.delete(account);
    }
}
