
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
@Table(name = "loan_payments")
@Data
public class LoanPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull
    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    // Null for a part-prepayment not linked to a scheduled EMI
    private Long emiScheduleId;

    // EMI or PREPAYMENT
    @NotNull
    @Column(nullable = false, length = 15)
    private String paymentType;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal principalPaid;

    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal interestPaid;

    @NotNull
    @Column(nullable = false)
    private LocalDate paymentDate;

    @NotNull
    @Column(name = "bank_account_id", nullable = false)
    private Long bankAccountId;

    private Long bankTransactionId;

    // REDUCE_EMI or REDUCE_TENURE; used for prepayments
    @Size(max = 20)
    private String repaymentStrategy;

    @Size(max = 250)
    private String description;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
