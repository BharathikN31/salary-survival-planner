
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "commitment_occurrences",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_commitment_occurrence",
                        columnNames = {"commitment_id", "due_date"}
                )
        }
)
@Data
public class CommitmentOccurrence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull
    @Column(name = "commitment_id", nullable = false)
    private Long commitmentId;

    @NotNull
    @Column(name = "salary_cycle_id")
    private Long salaryCycleId;

    @NotNull
    @Column(nullable = false)
    private LocalDate dueDate;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    // PAID or UNPAID
    @Column(nullable = false, length = 10)
    private String status = "UNPAID";

    private LocalDate paidDate;

    // Bank account used for payment
    private Long bankAccountId;

    // Corresponding bank ledger entry
    private Long bankTransactionId;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (status == null) {
            status = "UNPAID";
        }
    }
}
