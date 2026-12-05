package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.CommitmentOccurrence;
import com.salaryplanner.salary_survival_planner.entity.FinancialCommitment;
import com.salaryplanner.salary_survival_planner.entity.SalaryCycle;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.CommitmentOccurrenceRepository;
import com.salaryplanner.salary_survival_planner.repository.FinancialCommitmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class CommitmentOccurrenceService {

    private final CommitmentOccurrenceRepository occurrenceRepository;
    private final FinancialCommitmentRepository commitmentRepository;
    private final CurrentUserService currentUserService;
    private final BankLedgerService bankLedgerService;

    public CommitmentOccurrenceService(
            CommitmentOccurrenceRepository occurrenceRepository,
            FinancialCommitmentRepository commitmentRepository,
            CurrentUserService currentUserService,
            BankLedgerService bankLedgerService) {

        this.occurrenceRepository = occurrenceRepository;
        this.commitmentRepository = commitmentRepository;
        this.currentUserService = currentUserService;
        this.bankLedgerService = bankLedgerService;
    }


    @Transactional
    public List<CommitmentOccurrence> generateOccurrences(SalaryCycle cycle) {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate cycleStart = cycle.getStartDate();

        LocalDate cycleEnd = cycle.getEndDate() != null
                ? cycle.getEndDate()
                : cycleStart.plusMonths(1).minusDays(1);

        if (cycleStart == null || cycleEnd.isBefore(cycleStart)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid salary cycle dates"
            );
        }

        List<FinancialCommitment> commitments =
                commitmentRepository.findByUserIdAndActiveTrue(userId);

        List<CommitmentOccurrence> generated = new ArrayList<>();

        for (FinancialCommitment commitment : commitments) {

            if (commitment.getDueDate() == null
                    || commitment.getAmount() == null) {
                continue;
            }

            LocalDate dueDate = commitment.getDueDate();
            LocalDate commitmentEndDate = commitment.getEndDate();

            String frequency = commitment.getFrequency();

            if (frequency == null || frequency.isBlank()) {
                frequency = Boolean.TRUE.equals(commitment.getRecurring())
                        ? "MONTHLY"
                        : "ONCE";
            }

            frequency = frequency.trim().toUpperCase(Locale.ROOT);

            // Ignore commitments whose end date is before their first due date.
            if (commitmentEndDate != null
                    && dueDate.isAfter(commitmentEndDate)) {
                continue;
            }

            // Ignore commitments that have already ended before this cycle.
            if (commitmentEndDate != null
                    && commitmentEndDate.isBefore(cycleStart)) {
                continue;
            }

            // Move recurring dates forward until they reach this cycle.
            // Never advance beyond the commitment end date.
            while (dueDate.isBefore(cycleStart)
                    && !"ONCE".equals(frequency)) {

                LocalDate nextDate = nextDueDate(dueDate, frequency);

                if (commitmentEndDate != null
                        && nextDate.isAfter(commitmentEndDate)) {
                    break;
                }

                dueDate = nextDate;
            }

            // Do not generate occurrences outside the cycle or commitment period.
            if (dueDate.isBefore(cycleStart)
                    || dueDate.isAfter(cycleEnd)
                    || (commitmentEndDate != null
                    && dueDate.isAfter(commitmentEndDate))) {
                continue;
            }

            while (!dueDate.isAfter(cycleEnd)
                    && (commitmentEndDate == null
                    || !dueDate.isAfter(commitmentEndDate))) {

                boolean alreadyExists =
                        occurrenceRepository
                                .existsByCommitmentIdAndDueDateAndUserId(
                                        commitment.getId(),
                                        dueDate,
                                        userId
                                );

                if (!alreadyExists) {

                    CommitmentOccurrence occurrence =
                            new CommitmentOccurrence();

                    occurrence.setUserId(userId);
                    occurrence.setCommitmentId(commitment.getId());
                    occurrence.setSalaryCycleId(cycle.getId());
                    occurrence.setDueDate(dueDate);
                    occurrence.setAmount(commitment.getAmount());
                    occurrence.setStatus("UNPAID");

                    generated.add(occurrenceRepository.save(occurrence));
                }

                if ("ONCE".equals(frequency)) {
                    break;
                }

                dueDate = nextDueDate(dueDate, frequency);
            }
        }

        return generated;
    }


    private LocalDate nextDueDate(
            LocalDate currentDate,
            String frequency) {

        return switch (frequency) {
            case "WEEKLY" -> currentDate.plusWeeks(1);
            case "MONTHLY" -> currentDate.plusMonths(1);
            case "YEARLY" -> currentDate.plusYears(1);
            default -> currentDate.plusMonths(1);
        };
    }

    public List<CommitmentOccurrence> getAllOccurrences() {

        Long userId = currentUserService.getCurrentUserId();

        return occurrenceRepository
                .findByUserIdOrderByDueDateAsc(userId);
    }

    public List<CommitmentOccurrence> getOccurrencesForCycle(
            Long salaryCycleId) {

        Long userId = currentUserService.getCurrentUserId();

        return occurrenceRepository.findBySalaryCycleIdAndUserId(
                salaryCycleId,
                userId
        );
    }

    @Transactional
    public CommitmentOccurrence payOccurrence(
            Long occurrenceId,
            Long bankAccountId,
            LocalDate paidDate) {

        Long userId = currentUserService.getCurrentUserId();

        CommitmentOccurrence occurrence =
                occurrenceRepository.findByIdAndUserId(
                        occurrenceId,
                        userId
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "Commitment occurrence not found"
                ));

        if ("PAID".equalsIgnoreCase(occurrence.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This commitment occurrence is already paid"
            );
        }if (paidDate == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment date is required"
            );
        }

        if (paidDate.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment date cannot be in the future"
            );
        }

        FinancialCommitment commitment =
                commitmentRepository.findByIdAndUserId(
                        occurrence.getCommitmentId(),
                        userId
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "Commitment not found"
                ));

        if ("EMI".equalsIgnoreCase(commitment.getCommitmentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Loan EMI payments must be processed through the loan payment service"
            );
        }

        var transaction = bankLedgerService.recordDebit(
                bankAccountId,
                occurrence.getAmount(),
                paidDate,
                "COMMITMENT",
                occurrence.getId(),
                commitment.getName()
        );

        occurrence.setStatus("PAID");
        occurrence.setPaidDate(paidDate);
        occurrence.setBankAccountId(bankAccountId);
        occurrence.setBankTransactionId(transaction.getId());

        return occurrenceRepository.save(occurrence);
    }

    @Transactional
    public void markOccurrencePaidForLoanEmi(
            Long commitmentId,
            LocalDate dueDate,
            LocalDate paidDate,
            Long bankAccountId,
            Long bankTransactionId) {

        Long userId = currentUserService.getCurrentUserId();

        occurrenceRepository
                .findByCommitmentIdAndDueDateAndUserId(
                        commitmentId,
                        dueDate,
                        userId
                )
                .ifPresent(occurrence -> {

                    occurrence.setStatus("PAID");
                    occurrence.setPaidDate(paidDate);
                    occurrence.setBankAccountId(bankAccountId);
                    occurrence.setBankTransactionId(bankTransactionId);

                    occurrenceRepository.save(occurrence);
                });
    }
}