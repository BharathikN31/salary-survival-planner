
package com.salaryplanner.salary_survival_planner.controller;

import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import com.salaryplanner.salary_survival_planner.service.InvestmentTransactionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/investment-transactions")
@Validated
public class InvestmentTransactionController {

    private final InvestmentTransactionService transactionService;

    public InvestmentTransactionController(
            InvestmentTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<InvestmentTransaction> addTransaction(
            @Valid @RequestBody InvestmentTransaction transaction) {

        InvestmentTransaction savedTransaction =
                transactionService.addTransaction(transaction);

        return new ResponseEntity<>(
                savedTransaction, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<InvestmentTransaction>> getUserTransactions() {

        return ResponseEntity.ok(
                transactionService.getUserTransactions());
    }

    @GetMapping("/goal/{goalId}")
    public ResponseEntity<List<InvestmentTransaction>> getGoalTransactions(
            @PathVariable @Positive(message = "Goal ID must be positive")
            Long goalId) {

        return ResponseEntity.ok(
                transactionService.getGoalTransactions(goalId));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<InvestmentTransaction>> getMonthlyTransactions(

            @RequestParam
            @Min(value = 2020, message = "Year must be 2020 or later")
            @Max(value = 2100, message = "Year cannot exceed 2100")
            int year,

            @RequestParam
            @Min(value = 1, message = "Month must be between 1 and 12")
            @Max(value = 12, message = "Month must be between 1 and 12")
            int month) {

        return ResponseEntity.ok(
                transactionService.getMonthlyTransactions(year, month));
    }

    @DeleteMapping("/{transactionId}")
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable
            @Positive(message = "Transaction ID must be positive")
            Long transactionId) {

        transactionService.deleteTransaction(transactionId);

        return ResponseEntity.noContent().build();
    }
}