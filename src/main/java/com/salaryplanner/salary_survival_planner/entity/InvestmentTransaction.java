
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "investment_transactions")
@Data
public class InvestmentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Positive(message = "Savings goal ID must be positive")
    @Column(name = "savings_goal_id")
    private Long savingsGoalId;

    // SAVINGS or INVESTMENT; nullable for historical classification
    @Pattern(
            regexp = "(?i)SAVINGS|INVESTMENT",
            message = "Category must be SAVINGS or INVESTMENT"
    )
    @Column(length = 20)
    private String category;

    @NotNull(message = "Transaction type is required")
    @Pattern(
            regexp = "(?i)CONTRIBUTION|WITHDRAWAL",
            message = "Transaction type must be CONTRIBUTION or WITHDRAWAL"
    )
    @Column(nullable = false, length = 20)
    private String transactionType;

    @NotNull(message = "Transaction amount is required")
    @Positive(message = "Transaction amount must be greater than zero")
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotNull(message = "Transaction date is required")
    @Column(nullable = false)
    private LocalDate transactionDate;

    // Nullable for historical transactions
    @Column(name = "bank_account_id")
    private Long bankAccountId;

    @Size(max = 250)
    @Column(length = 250)
    private String description;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
