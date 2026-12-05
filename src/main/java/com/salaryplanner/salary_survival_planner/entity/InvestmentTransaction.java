
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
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

    @NotNull(message = "Savings goal ID is required")
    @Positive(message = "Savings goal ID must be positive")
    @Column(name = "savings_goal_id", nullable = false)
    private Long savingsGoalId;

    @NotBlank(message = "Transaction type is required")
    @Pattern(
            regexp = "(?i)CONTRIBUTION|WITHDRAWAL",
            message = "Transaction type must be CONTRIBUTION or WITHDRAWAL"
    )
    @Column(nullable = false, length = 20)
    private String transactionType;

    @NotNull(message = "Transaction amount is required")
    @Positive(message = "Transaction amount must be greater than zero")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @NotNull(message = "Transaction date is required")
    @Column(nullable = false)
    private LocalDate transactionDate;

    @Size(max = 250, message = "Description cannot exceed 250 characters")
    @Column(length = 250)
    private String description;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
