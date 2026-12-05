
package com.salaryplanner.salary_survival_planner.controller;

import com.salaryplanner.salary_survival_planner.dto.CommitmentOccurrencePaymentRequest;
import com.salaryplanner.salary_survival_planner.entity.CommitmentOccurrence;
import com.salaryplanner.salary_survival_planner.service.CommitmentOccurrenceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/commitment-occurrences")
public class CommitmentOccurrenceController {

    private final CommitmentOccurrenceService occurrenceService;

    public CommitmentOccurrenceController(
            CommitmentOccurrenceService occurrenceService) {
        this.occurrenceService = occurrenceService;
    }

    @GetMapping
    public ResponseEntity<List<CommitmentOccurrence>> getAllOccurrences() {
        return ResponseEntity.ok(
                occurrenceService.getAllOccurrences()
        );
    }

    @GetMapping("/cycle/{salaryCycleId}")
    public ResponseEntity<List<CommitmentOccurrence>> getOccurrencesForCycle(
            @PathVariable Long salaryCycleId) {

        return ResponseEntity.ok(
                occurrenceService.getOccurrencesForCycle(salaryCycleId)
        );
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<CommitmentOccurrence> payOccurrence(
            @PathVariable Long id,
            @Valid @RequestBody CommitmentOccurrencePaymentRequest request) {

        CommitmentOccurrence paidOccurrence =
                occurrenceService.payOccurrence(
                        id,
                        request.getBankAccountId(),
                        request.getPaidDate()
                );

        return ResponseEntity.ok(paidOccurrence);
    }
}
