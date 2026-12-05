
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class LoanEmiPaymentRequest {

    @NotNull
    private Long emiScheduleId;

    @NotNull
    private LocalDate paymentDate;

    @NotNull
    private Long bankAccountId;

    private String description;
}
