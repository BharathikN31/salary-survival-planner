package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.dto.*;
import com.salaryplanner.salary_survival_planner.entity.*;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

@Service
public class LoanService {

    private final LoanDetailsRepository loanRepository;
    private final LoanEmiScheduleRepository scheduleRepository;
    private final LoanPaymentRepository paymentRepository;
    private final FinancialCommitmentRepository commitmentRepository;
    private final CommitmentOccurrenceService occurrenceService;
    private final BankLedgerService bankLedgerService;
    private final CurrentUserService currentUserService;

    public LoanService(
            LoanDetailsRepository loanRepository,
            LoanEmiScheduleRepository scheduleRepository,
            LoanPaymentRepository paymentRepository,
            FinancialCommitmentRepository commitmentRepository,
            CommitmentOccurrenceService occurrenceService,
            BankLedgerService bankLedgerService,
            CurrentUserService currentUserService) {

        this.loanRepository = loanRepository;
        this.scheduleRepository = scheduleRepository;
        this.paymentRepository = paymentRepository;
        this.commitmentRepository = commitmentRepository;
        this.occurrenceService = occurrenceService;
        this.bankLedgerService = bankLedgerService;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public LoanSummary createLoan(LoanRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        String method = request.getInterestMethod()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!method.equals("FLAT")
                && !method.equals("REDUCING_BALANCE")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Interest method must be FLAT or REDUCING_BALANCE"
            );
        }

        if (request.getFirstEmiDate().isBefore(request.getLoanStartDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "First EMI date cannot be before the loan start date"
            );
        }

        // Create the EMI commitment under the existing Commitments module.
        FinancialCommitment commitment = new FinancialCommitment();

        commitment.setUserId(userId);
        commitment.setName(
                request.getLenderName() + " - " + request.getLoanType() + " EMI"
        );
        commitment.setAmount(request.getEmiAmount());
        commitment.setDueDate(request.getFirstEmiDate());
        commitment.setRecurring(true);
        commitment.setFrequency("MONTHLY");
        commitment.setCommitmentType("EMI");
        commitment.setActive(true);
        commitment.setEndDate(
                request.getFirstEmiDate()
                        .plusMonths(request.getTenureMonths() - 1L)
        );

        FinancialCommitment savedCommitment =
                commitmentRepository.save(commitment);

        LoanDetails loan = new LoanDetails();

        loan.setUserId(userId);
        loan.setCommitmentId(savedCommitment.getId());
        loan.setLenderName(request.getLenderName());
        loan.setLoanType(request.getLoanType().trim().toUpperCase(Locale.ROOT));
        loan.setOriginalPrincipal(request.getOriginalPrincipal());
        loan.setAnnualInterestRate(request.getAnnualInterestRate());
        loan.setInterestMethod(method);
        loan.setTenureMonths(request.getTenureMonths());
        loan.setEmiAmount(request.getEmiAmount());
        loan.setLoanStartDate(request.getLoanStartDate());
        loan.setFirstEmiDate(request.getFirstEmiDate());
        loan.setDueDay(request.getDueDay());
        loan.setOutstandingPrincipal(request.getOriginalPrincipal());
        loan.setRemainingInterest(BigDecimal.ZERO);
        loan.setRemainingEmis(request.getTenureMonths());
        loan.setStatus("ACTIVE");

        LoanDetails savedLoan = loanRepository.save(loan);

        generateSchedule(
                savedLoan,
                request.getFirstEmiDate(),
                1,
                request.getTenureMonths(),
                request.getEmiAmount()
        );

        updateRemainingInterest(savedLoan);

        return getLoanSummary(savedLoan.getId());
    }


    private void generateSchedule(
            LoanDetails loan,
            LocalDate firstDueDate,
            int firstInstallmentNumber,
            int maximumInstallments,
            BigDecimal emiAmount) {

        BigDecimal outstanding = loan.getOutstandingPrincipal();

        // Fixed base for the current schedule generation.
        // After prepayment, this will be the reduced principal.
        BigDecimal flatInterestBase = outstanding;

        BigDecimal monthlyRate = loan.getAnnualInterestRate()
                .divide(
                        BigDecimal.valueOf(1200),
                        12,
                        RoundingMode.HALF_UP
                );

        BigDecimal totalInterest = BigDecimal.ZERO;
        int generated = 0;

        for (int i = 0; i < maximumInstallments; i++) {

            if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            BigDecimal interest;

            if ("FLAT".equals(loan.getInterestMethod())) {
                interest = flatInterestBase
                        .multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP);
            } else {
                interest = outstanding
                        .multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP);
            }

            BigDecimal principalComponent =
                    emiAmount.subtract(interest);

            if (principalComponent.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "EMI is too low to cover the monthly interest"
                );
            }

            if (principalComponent.compareTo(outstanding) > 0) {
                principalComponent = outstanding;
            }

            BigDecimal actualEmi = principalComponent.add(interest);

            outstanding = outstanding.subtract(principalComponent)
                    .max(BigDecimal.ZERO);

            YearMonth dueMonth = YearMonth.from(firstDueDate)
                    .plusMonths(generated);

            int dueDay = Math.min(
                    loan.getDueDay(),
                    dueMonth.lengthOfMonth()
            );

            LocalDate dueDate = dueMonth.atDay(dueDay);

            LoanEmiSchedule schedule = new LoanEmiSchedule();

            schedule.setUserId(loan.getUserId());
            schedule.setLoanId(loan.getId());
            schedule.setInstallmentNumber(
                    firstInstallmentNumber + generated);
            schedule.setDueDate(dueDate);
            schedule.setEmiAmount(actualEmi);
            schedule.setPrincipalComponent(principalComponent);
            schedule.setInterestComponent(interest);
            schedule.setOutstandingPrincipalAfterEmi(outstanding);
            schedule.setStatus("UNPAID");

            scheduleRepository.save(schedule);

            totalInterest = totalInterest.add(interest);
            generated++;
        }

        if (outstanding.compareTo(new BigDecimal("0.01")) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The EMI and tenure do not repay the full loan. Increase the EMI or tenure."
            );
        }

        loan.setRemainingInterest(totalInterest);
        loan.setRemainingEmis(generated);

        loanRepository.save(loan);
    }



    @Transactional
    public LoanPayment payEmi(LoanEmiPaymentRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        LoanEmiSchedule schedule = scheduleRepository
                .findByIdAndUserId(
                        request.getEmiScheduleId(),
                        userId
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EMI schedule entry not found"
                ));

        if ("PAID".equalsIgnoreCase(schedule.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This EMI has already been paid"
            );
        }

        LoanDetails loan = loanRepository
                .findByIdAndUserIdForUpdate(schedule.getLoanId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(loan.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This loan is not active"
            );
        }

        // Only the earliest unpaid installment can be paid.
        List<LoanEmiSchedule> unpaidSchedules =
                scheduleRepository.findByLoanIdAndStatusOrderByDueDateAsc(
                        loan.getId(),
                        "UNPAID"
                );

        if (unpaidSchedules.isEmpty()
                || !unpaidSchedules.get(0).getId().equals(schedule.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pay the earliest unpaid EMI first"
            );
        }

        if (schedule.getPrincipalComponent()
                .compareTo(loan.getOutstandingPrincipal()) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "EMI principal component exceeds outstanding principal"
            );
        }

        LoanPayment payment = new LoanPayment();

        payment.setUserId(userId);
        payment.setLoanId(loan.getId());
        payment.setEmiScheduleId(schedule.getId());
        payment.setPaymentType("EMI");
        payment.setAmount(schedule.getEmiAmount());
        payment.setPrincipalPaid(schedule.getPrincipalComponent());
        payment.setInterestPaid(schedule.getInterestComponent());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setBankAccountId(request.getBankAccountId());
        payment.setDescription(request.getDescription());

        LoanPayment savedPayment = paymentRepository.save(payment);

        BankTransaction bankTransaction = bankLedgerService.recordDebit(
                request.getBankAccountId(),
                schedule.getEmiAmount(),
                request.getPaymentDate(),
                "EMI",
                savedPayment.getId(),
                "Loan EMI payment - " + loan.getLenderName()
        );

        savedPayment.setBankTransactionId(bankTransaction.getId());
        paymentRepository.save(savedPayment);

        schedule.setStatus("PAID");
        schedule.setPaidDate(request.getPaymentDate());
        scheduleRepository.save(schedule);

        occurrenceService.markOccurrencePaidForLoanEmi(
                loan.getCommitmentId(),
                schedule.getDueDate(),
                request.getPaymentDate(),
                request.getBankAccountId(),
                bankTransaction.getId()
        );

        BigDecimal newOutstanding = loan.getOutstandingPrincipal()
                .subtract(schedule.getPrincipalComponent())
                .max(BigDecimal.ZERO);

        loan.setOutstandingPrincipal(newOutstanding);

        updateRemainingInterest(loan);
        updateLoanStatus(loan);

        return savedPayment;
    }


    @Transactional
    public LoanPayment makePrepayment(
            Long loanId,
            LoanPrepaymentRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        LoanDetails loan = loanRepository
                .findByIdAndUserIdForUpdate(loanId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan not found"
                ));

        if (!"ACTIVE".equalsIgnoreCase(loan.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot prepay a closed loan"
            );
        }

        if (request.getAmount().compareTo(
                loan.getOutstandingPrincipal()) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Prepayment cannot exceed outstanding principal"
            );
        }

        String strategy = request.getRepaymentStrategy()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!strategy.equals("REDUCE_EMI")
                && !strategy.equals("REDUCE_TENURE")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Strategy must be REDUCE_EMI or REDUCE_TENURE"
            );
        }

        LoanPayment payment = new LoanPayment();

        payment.setUserId(userId);
        payment.setLoanId(loanId);
        payment.setPaymentType("PREPAYMENT");
        payment.setAmount(request.getAmount());
        payment.setPrincipalPaid(request.getAmount());
        payment.setInterestPaid(BigDecimal.ZERO);
        payment.setPaymentDate(request.getPaymentDate());
        payment.setBankAccountId(request.getBankAccountId());
        payment.setRepaymentStrategy(strategy);
        payment.setDescription(request.getDescription());

        LoanPayment savedPayment = paymentRepository.save(payment);

        BankTransaction bankTransaction = bankLedgerService.recordDebit(
                request.getBankAccountId(),
                request.getAmount(),
                request.getPaymentDate(),
                "PREPAYMENT",
                savedPayment.getId(),
                "Loan part-prepayment - " + loan.getLenderName()
        );

        savedPayment.setBankTransactionId(bankTransaction.getId());
        paymentRepository.save(savedPayment);

        BigDecimal newOutstanding = loan.getOutstandingPrincipal()
                .subtract(request.getAmount());

        loan.setOutstandingPrincipal(newOutstanding);

        List<LoanEmiSchedule> allSchedules =
                scheduleRepository.findByLoanIdAndUserIdOrderByInstallmentNumberAsc(
                        loanId,
                        userId
                );

        int lastPaidInstallment = 0;
        LocalDate nextDueDate = request.getPaymentDate().plusMonths(1);
        boolean nextDateFound = false;

        for (LoanEmiSchedule item : allSchedules) {

            if ("PAID".equalsIgnoreCase(item.getStatus())) {

                lastPaidInstallment = Math.max(
                        lastPaidInstallment,
                        item.getInstallmentNumber()
                );

            } else if (!nextDateFound) {

                nextDueDate = item.getDueDate();
                nextDateFound = true;
            }
        }

        List<LoanEmiSchedule> unpaidSchedules =
                scheduleRepository.findByLoanIdAndStatusOrderByDueDateAsc(
                        loanId,
                        "UNPAID"
                );

        int oldRemainingCount = unpaidSchedules.size();

        for (LoanEmiSchedule item : unpaidSchedules) {
            scheduleRepository.delete(item);
        }

        if (newOutstanding.compareTo(new BigDecimal("0.01")) <= 0) {

            loan.setOutstandingPrincipal(BigDecimal.ZERO);
            loan.setRemainingInterest(BigDecimal.ZERO);
            loan.setRemainingEmis(0);
            loan.setStatus("CLOSED");
            loan.setClosureDate(request.getPaymentDate());

            FinancialCommitment commitment =
                    commitmentRepository.findByIdAndUserId(
                            loan.getCommitmentId(),
                            userId
                    ).orElseThrow(() -> new ResourceNotFoundException(
                            "Loan commitment not found"
                    ));

            commitment.setActive(false);
            commitmentRepository.save(commitment);

            loanRepository.save(loan);
            return savedPayment;
        }

        if (oldRemainingCount <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No remaining EMI schedule is available"
            );
        }

        BigDecimal newEmi = loan.getEmiAmount();
        int newRemainingCount = oldRemainingCount;

        if ("REDUCE_EMI".equals(strategy)) {
            newEmi = calculateReducedEmi(
                    loan,
                    newOutstanding,
                    oldRemainingCount
            );
        } else {
            newRemainingCount = calculateReducedTenure(
                    loan,
                    newOutstanding,
                    loan.getEmiAmount()
            );
        }

        loan.setEmiAmount(newEmi);
        loan.setRemainingEmis(newRemainingCount);

        generateSchedule(
                loan,
                nextDueDate,
                lastPaidInstallment + 1,
                newRemainingCount,
                newEmi
        );

        updateRemainingInterest(loan);

        FinancialCommitment commitment =
                commitmentRepository.findByIdAndUserId(
                        loan.getCommitmentId(),
                        userId
                ).orElseThrow(() -> new ResourceNotFoundException(
                        "Loan commitment not found"
                ));

        commitment.setAmount(newEmi);
        commitmentRepository.save(commitment);

        return savedPayment;
    }

    private BigDecimal calculateReducedEmi(
            LoanDetails loan,
            BigDecimal principal,
            int months) {

        BigDecimal monthlyRate = loan.getAnnualInterestRate()
                .divide(
                        BigDecimal.valueOf(1200),
                        12,
                        RoundingMode.HALF_UP
                );

        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(
                    BigDecimal.valueOf(months),
                    2,
                    RoundingMode.CEILING
            );
        }

        if ("FLAT".equals(loan.getInterestMethod())) {
            BigDecimal principalPart = principal.divide(
                    BigDecimal.valueOf(months),
                    2,
                    RoundingMode.CEILING
            );

            return principalPart.add(
                    principal.multiply(monthlyRate)
                            .setScale(2, RoundingMode.HALF_UP)
            );
        }

        double rate = monthlyRate.doubleValue();

        double factor = Math.pow(1 + rate, months);

        double emi = principal.doubleValue()
                * rate * factor / (factor - 1);

        return BigDecimal.valueOf(emi)
                .setScale(2, RoundingMode.CEILING);
    }

    private int calculateReducedTenure(
            LoanDetails loan,
            BigDecimal principal,
            BigDecimal emi) {

        BigDecimal monthlyRate = loan.getAnnualInterestRate()
                .divide(
                        BigDecimal.valueOf(1200),
                        12,
                        RoundingMode.HALF_UP
                );

        BigDecimal outstanding = principal;
        int months = 0;

        while (outstanding.compareTo(BigDecimal.ZERO) > 0
                && months < 600) {

            BigDecimal interest;

            if ("FLAT".equals(loan.getInterestMethod())) {
                interest = principal.multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP);
            } else {
                interest = outstanding.multiply(monthlyRate)
                        .setScale(2, RoundingMode.HALF_UP);
            }

            BigDecimal principalPart = emi.subtract(interest);

            if (principalPart.compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Current EMI cannot cover the interest after prepayment"
                );
            }

            outstanding = outstanding.subtract(principalPart);
            months++;
        }

        if (outstanding.compareTo(new BigDecimal("0.01")) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to calculate the reduced loan tenure"
            );
        }

        return months;
    }

    private void updateRemainingInterest(LoanDetails loan) {

        BigDecimal remainingInterest =
                scheduleRepository
                        .findByLoanIdAndStatusOrderByDueDateAsc(
                                loan.getId(),
                                "UNPAID"
                        )
                        .stream()
                        .map(LoanEmiSchedule::getInterestComponent)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        loan.setRemainingInterest(remainingInterest);
        loan.setRemainingEmis(
                (int) scheduleRepository.countByLoanIdAndUserIdAndStatus(
                        loan.getId(),
                        loan.getUserId(),
                        "UNPAID"
                )
        );

        loanRepository.save(loan);
    }

    private void updateLoanStatus(LoanDetails loan) {

        if (loan.getRemainingEmis() == 0
                || loan.getOutstandingPrincipal()
                .compareTo(new BigDecimal("0.01")) <= 0) {

            loan.setOutstandingPrincipal(BigDecimal.ZERO);
            loan.setRemainingInterest(BigDecimal.ZERO);
            loan.setRemainingEmis(0);
            loan.setStatus("CLOSED");
            loan.setClosureDate(LocalDate.now());

            commitmentRepository.findByIdAndUserId(
                    loan.getCommitmentId(),
                    loan.getUserId()
            ).ifPresent(commitment -> {
                commitment.setActive(false);
                commitmentRepository.save(commitment);
            });
        }

        loanRepository.save(loan);
    }

    public List<LoanDetails> getAllLoans() {

        Long userId = currentUserService.getCurrentUserId();

        return loanRepository.findByUserId(userId);
    }

    public LoanDetails getLoan(Long loanId) {

        Long userId = currentUserService.getCurrentUserId();

        return loanRepository.findByIdAndUserId(loanId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loan not found"
                ));
    }

    public List<LoanEmiSchedule> getLoanSchedule(Long loanId) {

        Long userId = currentUserService.getCurrentUserId();

        getLoan(loanId);

        return scheduleRepository
                .findByLoanIdAndUserIdOrderByInstallmentNumberAsc(
                        loanId,
                        userId
                );
    }

    public List<LoanPayment> getLoanPayments(Long loanId) {

        Long userId = currentUserService.getCurrentUserId();

        getLoan(loanId);

        return paymentRepository
                .findByLoanIdAndUserIdOrderByPaymentDateDesc(
                        loanId,
                        userId
                );
    }

    public LoanSummary getLoanSummary(Long loanId) {

        Long userId = currentUserService.getCurrentUserId();

        LoanDetails loan = loanRepository.findByIdAndUserId(
                loanId,
                userId
        ).orElseThrow(() -> new ResourceNotFoundException(
                "Loan not found"
        ));

        List<LoanPayment> payments =
                paymentRepository.findByLoanIdAndUserIdOrderByPaymentDateDesc(
                        loanId,
                        userId
                );

        BigDecimal interestPaid = payments.stream()
                .map(LoanPayment::getInterestPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal principalPaid = payments.stream()
                .map(LoanPayment::getPrincipalPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<LoanEmiSchedule> schedules =
                scheduleRepository
                        .findByLoanIdAndUserIdOrderByInstallmentNumberAsc(
                                loanId,
                                userId
                        );

        LocalDate nextDueDate = schedules.stream()
                .filter(s -> "UNPAID".equalsIgnoreCase(s.getStatus()))
                .map(LoanEmiSchedule::getDueDate)
                .findFirst()
                .orElse(null);

        int paidEmis = (int) schedules.stream()
                .filter(s -> "PAID".equalsIgnoreCase(s.getStatus()))
                .count();

        LoanSummary summary = new LoanSummary();

        summary.setLoanId(loan.getId());
        summary.setCommitmentId(loan.getCommitmentId());
        summary.setLenderName(loan.getLenderName());
        summary.setLoanType(loan.getLoanType());
        summary.setOriginalPrincipal(loan.getOriginalPrincipal());
        summary.setOutstandingPrincipal(loan.getOutstandingPrincipal());
        summary.setAnnualInterestRate(loan.getAnnualInterestRate());
        summary.setEmiAmount(loan.getEmiAmount());
        summary.setTenureMonths(loan.getTenureMonths());
        summary.setTotalEmis(loan.getTenureMonths());
        summary.setPaidEmis(paidEmis);
        summary.setRemainingEmis(loan.getRemainingEmis());
        summary.setTotalPrincipalPaid(principalPaid);
        summary.setTotalInterestPaid(interestPaid);
        summary.setRemainingInterest(loan.getRemainingInterest());
        summary.setNextEmiDueDate(nextDueDate);
        summary.setStatus(loan.getStatus());

        return summary;
    }
}