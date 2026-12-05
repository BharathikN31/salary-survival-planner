
package com.salaryplanner.salary_survival_planner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BankAccountRequest {

    @NotBlank(message = "Account name is required")
    @Size(max = 100)
    private String accountName;

    @NotNull(message = "Opening balance is required")
    @PositiveOrZero(message = "Opening balance cannot be negative")
    private BigDecimal openingBalance;
}
