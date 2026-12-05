
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CommitmentPaymentRequest {

    @NotNull
    private LocalDate paidDate;

    @NotNull
    private Long bankAccountId;
}
