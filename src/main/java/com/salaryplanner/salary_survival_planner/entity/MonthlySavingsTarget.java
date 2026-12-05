
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "monthly_savings_targets",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_monthly_savings_user_year_month",
                        columnNames = {"user_id", "target_year", "target_month"}
                )
        }
)
@Data
public class MonthlySavingsTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull(message = "Target year is required")
    @Min(value = 2020, message = "Target year must be between 2020 and 2100")
    @Max(value = 2100, message = "Target year must be between 2020 and 2100")
    @Column(name = "target_year", nullable = false)
    private Integer targetYear;

    @NotNull(message = "Target month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    @Column(name = "target_month", nullable = false)
    private Integer targetMonth;

    @NotNull(message = "Target amount is required")
    @Positive(message = "Target amount must be greater than zero")
    @Column(name = "target_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal targetAmount;

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
