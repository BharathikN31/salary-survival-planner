
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity

public class FinancialCommitment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotBlank(message = "Commitment name is required")
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    @NotNull(message = "Commitment amount is required")
    @Positive(message = "Commitment amount must be greater than zero")
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotNull(message = "Due date is required")
    @Column(nullable = false)
    private LocalDate dueDate;

    @NotNull(message = "Recurring status is required")
    @Column(nullable = false)
    private Boolean recurring;

    // ONCE, WEEKLY, MONTHLY, YEARLY
    @Column(length = 20)
    private String frequency;

    // GENERAL or EMI
    @Column(name = "commitment_type", nullable = false, length = 20)
    private String commitmentType = "GENERAL";

    @Column(nullable = false)
    private Boolean active = true;

    private LocalDate endDate;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (commitmentType == null) {
            commitmentType = "GENERAL";
        }

        if (active == null) {
            active = true;
        }
    }
}
