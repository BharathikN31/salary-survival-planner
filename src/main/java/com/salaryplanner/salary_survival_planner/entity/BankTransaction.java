
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions")
@Data
public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull
    @Column(name = "bank_account_id", nullable = false)
    private Long bankAccountId;

    // CREDIT or DEBIT
    @NotNull
    @Column(nullable = false, length = 10)
    private String transactionType;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotNull
    @Column(nullable = false)
    private LocalDate transactionDate;

    // SALARY, EXPENSE, SAVINGS, INVESTMENT,
    // COMMITMENT, EMI, PREPAYMENT, OPENING_BALANCE, REVERSAL
    @NotNull
    @Column(nullable = false, length = 30)
    private String sourceType;

    // ID of the source record
    private Long sourceId;

    // Original ledger entry ID when this is a reversal
    private Long reversesTransactionId;

    @Size(max = 250)
    @Column(length = 250)
    private String description;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
