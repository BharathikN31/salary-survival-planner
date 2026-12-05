
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.Expense;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.ExpenseRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CurrentUserService currentUserService;
    private final BankLedgerService bankLedgerService;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            CurrentUserService currentUserService,
            BankLedgerService bankLedgerService) {

        this.expenseRepository = expenseRepository;
        this.currentUserService = currentUserService;
        this.bankLedgerService = bankLedgerService;
    }

    @Transactional
    public Expense addExpense(Expense newExpense) {

        Long userId = currentUserService.getCurrentUserId();

        if (newExpense.getBankAccountId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select the bank account used for this expense"
            );
        }

        newExpense.setId(null);
        newExpense.setUserId(userId);

        Expense savedExpense = expenseRepository.save(newExpense);

        bankLedgerService.recordDebit(
                savedExpense.getBankAccountId(),
                savedExpense.getAmount(),
                savedExpense.getExpenseDate(),
                "EXPENSE",
                savedExpense.getId(),
                savedExpense.getTitle()
        );

        return savedExpense;
    }

    public Expense getExpenseById(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        return expenseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Expense not found with ID: " + id
                ));
    }

    public List<Expense> getAllExpenses() {

        Long userId = currentUserService.getCurrentUserId();

        return expenseRepository.findByUserId(userId);
    }

    @Transactional
    public Expense updateExpense(Long id, Expense modifyExpense) {

        Expense existingExpense = getExpenseById(id);

        if (modifyExpense.getBankAccountId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select the bank account used for this expense"
            );
        }

        bankLedgerService.reverseSourceMovement(
                "EXPENSE",
                existingExpense.getId()
        );

        existingExpense.setTitle(modifyExpense.getTitle());
        existingExpense.setAmount(modifyExpense.getAmount());
        existingExpense.setCategory(modifyExpense.getCategory());
        existingExpense.setExpenseDate(modifyExpense.getExpenseDate());
        existingExpense.setBankAccountId(
                modifyExpense.getBankAccountId()
        );

        Expense savedExpense = expenseRepository.save(existingExpense);

        bankLedgerService.recordDebit(
                savedExpense.getBankAccountId(),
                savedExpense.getAmount(),
                savedExpense.getExpenseDate(),
                "EXPENSE",
                savedExpense.getId(),
                savedExpense.getTitle()
        );

        return savedExpense;
    }

    @Transactional
    public void deleteExpense(Long id) {

        Expense expense = getExpenseById(id);

        bankLedgerService.reverseSourceMovement(
                "EXPENSE",
                expense.getId()
        );

        expenseRepository.delete(expense);
    }
}
