
package com.salaryplanner.salary_survival_planner.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "loan_details",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_loan_commitment",
                        columnNames = {"commitment_id"}
                )
        }
)
@Data
public class LoanDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull
    @Column(name = "commitment_id", nullable = false)
    private Long commitmentId;

    @NotNull
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String lenderName;

    // PERSONAL, HOME, VEHICLE, EDUCATION, GOLD, OTHER
    @NotNull
    @Column(nullable = false, length = 30)
    private String loanType;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal originalPrincipal;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal annualInterestRate;

    // REDUCING_BALANCE or FLAT
    @NotNull
    @Column(nullable = false, length = 20)
    private String interestMethod;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Integer tenureMonths;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal emiAmount;

    @NotNull
    @Column(nullable = false)
    private LocalDate loanStartDate;

    @NotNull
    @Column(nullable = false)
    private LocalDate firstEmiDate;

    // Day of month on which EMI is due
    @NotNull
    @Positive
    @Column(nullable = false)
    private Integer dueDay;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal outstandingPrincipal;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal remainingInterest;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Integer remainingEmis;

    // ACTIVE or CLOSED
    @Column(nullable = false, length = 10)
    private String status = "ACTIVE";

    private LocalDate closureDate;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();

        if (status == null) {
            status = "ACTIVE";
        }
    }
}
