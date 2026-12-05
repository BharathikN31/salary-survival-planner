
package com.salaryplanner.salary_survival_planner.controller;

import com.salaryplanner.salary_survival_planner.entity.FinancialCommitment;
import com.salaryplanner.salary_survival_planner.service.FinancialCommitmentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/commitments")
public class FinancialCommitmentController {

    private final FinancialCommitmentService financialCommitmentService;

    public FinancialCommitmentController(
            FinancialCommitmentService financialCommitmentService) {
        this.financialCommitmentService = financialCommitmentService;
    }

    @PostMapping
    public ResponseEntity<FinancialCommitment> addCommitment(
            @Valid @RequestBody FinancialCommitment newCommitment) {

        return new ResponseEntity<>(
                financialCommitmentService.addCommitment(newCommitment),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<FinancialCommitment> updateCommitment(
            @PathVariable Long id,
            @Valid @RequestBody FinancialCommitment updatedCommitment) {

        return ResponseEntity.ok(
                financialCommitmentService.updateCommitment(
                        id,
                        updatedCommitment
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<FinancialCommitment> getCommitmentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                financialCommitmentService.getCommitmentById(id)
        );
    }

    @GetMapping
    public ResponseEntity<List<FinancialCommitment>> getAllCommitments() {

        return ResponseEntity.ok(
                financialCommitmentService.getAllCommitments()
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommitment(
            @PathVariable Long id) {

        financialCommitmentService.deleteCommitment(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reactivate")
    public ResponseEntity<FinancialCommitment> reactivateCommitment(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                financialCommitmentService.reactivateCommitment(id)
        );
    }
}
