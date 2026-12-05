
package com.salaryplanner.salary_survival_planner.controller;

import com.salaryplanner.salary_survival_planner.dto.MonthlySavingsSummary;
import com.salaryplanner.salary_survival_planner.entity.MonthlySavingsTarget;
import com.salaryplanner.salary_survival_planner.service.MonthlySavingsTrackerService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/monthly-savings")
@Validated
public class MonthlySavingsTrackerController {

    @Autowired
    private MonthlySavingsTrackerService monthlySavingsTrackerService;

    @PostMapping("/target")
    public ResponseEntity<MonthlySavingsTarget> saveTarget(
            @Valid @RequestBody MonthlySavingsTarget target) {

        MonthlySavingsTarget savedTarget =
                monthlySavingsTrackerService.saveTarget(target);

        return new ResponseEntity<>(
                savedTarget,
                HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<MonthlySavingsSummary> getMonthlySavingsSummary(
            @RequestParam
            @Min(value = 2020, message = "Year must be between 2020 and 2100")
            @Max(value = 2100, message = "Year must be between 2020 and 2100")
            int year,

            @RequestParam
            @Min(value = 1, message = "Month must be between 1 and 12")
            @Max(value = 12, message = "Month must be between 1 and 12")
            int month) {

        MonthlySavingsSummary summary =
                monthlySavingsTrackerService.getMonthlySavingsSummary(
                        year,
                        month
                );

        return ResponseEntity.ok(summary);
    }
}
