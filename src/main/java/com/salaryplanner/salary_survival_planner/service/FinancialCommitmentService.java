
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.FinancialCommitment;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.FinancialCommitmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class FinancialCommitmentService {

    private final FinancialCommitmentRepository commitmentRepository;
    private final CurrentUserService currentUserService;

    public FinancialCommitmentService(
            FinancialCommitmentRepository commitmentRepository,
            CurrentUserService currentUserService) {
        this.commitmentRepository = commitmentRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public FinancialCommitment addCommitment(
            FinancialCommitment newCommitment) {

        Long userId = currentUserService.getCurrentUserId();

        newCommitment.setId(null);
        newCommitment.setUserId(userId);

        normalizeCommitment(newCommitment);

        newCommitment.setActive(true);

        return commitmentRepository.save(newCommitment);
    }

    @Transactional
    public FinancialCommitment updateCommitment(
            Long id,
            FinancialCommitment updatedCommitment) {

        FinancialCommitment existing = getCommitmentById(id);

        if (!Boolean.TRUE.equals(existing.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot update an inactive commitment. Reactivate it first."
            );
        }

        normalizeCommitment(updatedCommitment);

        // Update only master commitment details.
        // Existing occurrences remain unchanged.
        existing.setName(updatedCommitment.getName());
        existing.setAmount(updatedCommitment.getAmount());
        existing.setDueDate(updatedCommitment.getDueDate());
        existing.setRecurring(updatedCommitment.getRecurring());
        existing.setFrequency(updatedCommitment.getFrequency());
        existing.setCommitmentType(updatedCommitment.getCommitmentType());
        existing.setEndDate(updatedCommitment.getEndDate());

        return commitmentRepository.save(existing);
    }

    private void normalizeCommitment(FinancialCommitment commitment) {

        if (commitment.getName() == null
                || commitment.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commitment name is required"
            );
        }

        if (commitment.getAmount() == null
                || commitment.getAmount().signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commitment amount must be greater than zero"
            );
        }

        if (commitment.getDueDate() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Due date is required"
            );
        }

        if (commitment.getRecurring() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recurring status is required"
            );
        }

        if (commitment.getEndDate() != null
                && commitment.getEndDate().isBefore(commitment.getDueDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before the due date"
            );
        }

        String type = commitment.getCommitmentType();

        type = (type == null || type.isBlank())
                ? "GENERAL"
                : type.trim().toUpperCase(Locale.ROOT);

        if (!Set.of("GENERAL", "EMI").contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Commitment type must be GENERAL or EMI"
            );
        }

        commitment.setCommitmentType(type);

        if (!commitment.getRecurring()) {
            commitment.setFrequency("ONCE");
            return;
        }

        String frequency = commitment.getFrequency();

        frequency = (frequency == null || frequency.isBlank())
                ? "MONTHLY"
                : frequency.trim().toUpperCase(Locale.ROOT);

        if (!Set.of("WEEKLY", "MONTHLY", "YEARLY").contains(frequency)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recurring frequency must be WEEKLY, MONTHLY or YEARLY"
            );
        }

        commitment.setFrequency(frequency);
    }

    public FinancialCommitment getCommitmentById(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        return commitmentRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Financial commitment not found with ID: " + id
                ));
    }

    public List<FinancialCommitment> getAllCommitments() {

        Long userId = currentUserService.getCurrentUserId();

        return commitmentRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteCommitment(Long id) {

        FinancialCommitment commitment = getCommitmentById(id);

        commitment.setActive(false);

        commitmentRepository.save(commitment);
    }

    @Transactional
    public FinancialCommitment reactivateCommitment(Long id) {

        FinancialCommitment commitment = getCommitmentById(id);

        if (commitment.getEndDate() != null
                && commitment.getEndDate().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot reactivate a commitment whose end date has passed"
            );
        }

        commitment.setActive(true);

        return commitmentRepository.save(commitment);
    }
}
