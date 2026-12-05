package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.PaymentReminder;
import com.salaryplanner.salary_survival_planner.entity.*;
import com.salaryplanner.salary_survival_planner.repository.*;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class PaymentReminderService {

    private final CommitmentOccurrenceRepository occurrenceRepository;
    private final FinancialCommitmentRepository commitmentRepository;
    private final LoanDetailsRepository loanRepository;
    private final LoanEmiScheduleRepository scheduleRepository;
    private final CurrentUserService currentUserService;

    public PaymentReminderService(
            CommitmentOccurrenceRepository occurrenceRepository,
            FinancialCommitmentRepository commitmentRepository,
            LoanDetailsRepository loanRepository,
            LoanEmiScheduleRepository scheduleRepository,
            CurrentUserService currentUserService) {

        this.occurrenceRepository = occurrenceRepository;
        this.commitmentRepository = commitmentRepository;
        this.loanRepository = loanRepository;
        this.scheduleRepository = scheduleRepository;
        this.currentUserService = currentUserService;
    }

    public List<PaymentReminder> getPaymentReminders() {

        Long userId = currentUserService.getCurrentUserId();

        LocalDate today = LocalDate.now();
        LocalDate reminderLimit = today.plusDays(30);

        List<PaymentReminder> reminders = new ArrayList<>();

        // General commitment occurrences.
        List<CommitmentOccurrence> occurrences =
                occurrenceRepository.findByUserIdAndDueDateBetweenOrderByDueDateAsc(
                        userId,
                        today.minusYears(10),
                        reminderLimit
                );

        for (CommitmentOccurrence occurrence : occurrences) {

            if (!"UNPAID".equalsIgnoreCase(occurrence.getStatus())) {
                continue;
            }

            FinancialCommitment commitment =
                    commitmentRepository.findByIdAndUserId(
                            occurrence.getCommitmentId(),
                            userId
                    ).orElse(null);

            if (commitment == null
                    || "EMI".equalsIgnoreCase(
                    commitment.getCommitmentType())) {
                continue;
            }

            PaymentReminder reminder = new PaymentReminder();

            reminder.setUserId(userId);
            reminder.setCommitmentId(commitment.getId());
            reminder.setOccurrenceId(occurrence.getId());
            reminder.setPaymentName(commitment.getName());
            reminder.setAmount(occurrence.getAmount());
            reminder.setDueDate(occurrence.getDueDate());
            reminder.setPaymentStatus("UNPAID");

            setReminderStatus(reminder, today);

            reminders.add(reminder);
        }

        // Loan EMI reminders.
        List<LoanEmiSchedule> unpaidEmis =
                scheduleRepository
                        .findByUserIdAndStatusAndDueDateLessThanEqualOrderByDueDateAsc(
                                userId,
                                "UNPAID",
                                reminderLimit
                        );

        for (LoanEmiSchedule emi : unpaidEmis) {

            LoanDetails loan = loanRepository.findByIdAndUserId(
                    emi.getLoanId(),
                    userId
            ).orElse(null);

            if (loan == null
                    || !"ACTIVE".equalsIgnoreCase(loan.getStatus())) {
                continue;
            }

            PaymentReminder reminder = new PaymentReminder();

            reminder.setUserId(userId);
            reminder.setCommitmentId(loan.getCommitmentId());
            reminder.setPaymentName(
                    loan.getLenderName() + " EMI"
            );
            reminder.setAmount(emi.getEmiAmount());
            reminder.setDueDate(emi.getDueDate());
            reminder.setPaymentStatus("UNPAID");

            setReminderStatus(reminder, today);

            reminders.add(reminder);
        }

        reminders.sort(
                (first, second) ->
                        first.getDueDate().compareTo(second.getDueDate())
        );

        return reminders;
    }

    private void setReminderStatus(
            PaymentReminder reminder,
            LocalDate today) {

        long daysRemaining = ChronoUnit.DAYS.between(
                today,
                reminder.getDueDate()
        );

        reminder.setDaysRemaining(daysRemaining);

        if (daysRemaining < 0) {
            reminder.setReminderStatus("OVERDUE");
        } else if (daysRemaining == 0) {
            reminder.setReminderStatus("DUE TODAY");
        } else if (daysRemaining <= 7) {
            reminder.setReminderStatus("DUE SOON");
        } else {
            reminder.setReminderStatus("UPCOMING");
        }
    }
}