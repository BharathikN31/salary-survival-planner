
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class TransactionClassificationRequest {

    @NotBlank
    @Pattern(regexp = "(?i)SAVINGS|INVESTMENT")
    private String category;
}
