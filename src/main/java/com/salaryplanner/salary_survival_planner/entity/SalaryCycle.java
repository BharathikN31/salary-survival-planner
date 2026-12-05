
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "salary_cycles",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_salary_cycle_salary",
                        columnNames = {"salary_id"}
                )
        }
)
@Data
public class SalaryCycle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull
    @Column(name = "salary_id", nullable = false)
    private Long salaryId;

    @NotNull
    @Column(nullable = false)
    private LocalDate startDate;

    // Day before the next salary credit; null until next salary is recorded
    private LocalDate endDate;

    // Expected next salary date
    private LocalDate nextSalaryDate;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal salaryAmount;

    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal plannedSavings = BigDecimal.ZERO;

    // OPEN or CLOSED
    @Column(nullable = false, length = 10)
    private String status = "OPEN";

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (plannedSavings == null) {
            plannedSavings = BigDecimal.ZERO;
        }

        if (status == null) {
            status = "OPEN";
        }
    }
}
