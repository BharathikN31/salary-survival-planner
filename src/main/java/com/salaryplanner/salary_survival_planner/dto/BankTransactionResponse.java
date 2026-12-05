
package com.salaryplanner.salary_survival_planner.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class BankTransactionResponse {

    private Long id;

    private Long bankAccountId;

    private String transactionType;

    private BigDecimal amount;

    private LocalDate transactionDate;

    private String sourceType;

    private Long sourceId;

    private Long reversesTransactionId;

    private String description;

    private LocalDateTime createdAt;
}
