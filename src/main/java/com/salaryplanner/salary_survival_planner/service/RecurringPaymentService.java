
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.RecurringPayment;
import com.salaryplanner.salary_survival_planner.entity.CommitmentOccurrence;
import com.salaryplanner.salary_survival_planner.entity.FinancialCommitment;
import com.salaryplanner.salary_survival_planner.repository.CommitmentOccurrenceRepository;
import com.salaryplanner.salary_survival_planner.repository.FinancialCommitmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RecurringPaymentService {

    @Autowired
    private FinancialCommitmentRepository commitmentRepository;

    @Autowired
    private CommitmentOccurrenceRepository occurrenceRepository;

    @Autowired
    private CurrentUserService currentUserService;

    public List<RecurringPayment> getUpcomingRecurringPayments() {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate today = LocalDate.now();
        LocalDate upcomingLimit = today.plusDays(30);

        List<FinancialCommitment> commitments =
                commitmentRepository.findByUserId(userId);

        Set<Long> recurringCommitmentIds = new HashSet<>();

        for (FinancialCommitment commitment : commitments) {

            if (Boolean.TRUE.equals(commitment.getRecurring())
                    && Boolean.TRUE.equals(commitment.getActive())) {
                recurringCommitmentIds.add(commitment.getId());
            }
        }

        List<CommitmentOccurrence> occurrences =
                occurrenceRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(
                        userId, today, upcomingLimit);

        List<RecurringPayment> payments = new ArrayList<>();

        for (CommitmentOccurrence occurrence : occurrences) {

            if (!recurringCommitmentIds.contains(occurrence.getCommitmentId())) {
                continue;
            }

            if (!"UNPAID".equalsIgnoreCase(occurrence.getStatus())) {
                continue;
            }

            FinancialCommitment matchingCommitment = null;

            for (FinancialCommitment commitment : commitments) {
                if (commitment.getId().equals(occurrence.getCommitmentId())) {
                    matchingCommitment = commitment;
                    break;
                }
            }

            if (matchingCommitment == null) {
                continue;
            }

            long daysUntilDue = ChronoUnit.DAYS.between(
                    today, occurrence.getDueDate());

            RecurringPayment payment = new RecurringPayment();
            payment.setUserId(userId);
            payment.setPaymentName(matchingCommitment.getName());
            payment.setAmount(occurrence.getAmount());
            payment.setDueDate(occurrence.getDueDate());
            payment.setDaysUntilDue(daysUntilDue);

            if (daysUntilDue == 0) {
                payment.setPaymentStatus("DUE TODAY");
            } else {
                payment.setPaymentStatus("UPCOMING");
            }

            payments.add(payment);
        }

        return payments;
    }
}
