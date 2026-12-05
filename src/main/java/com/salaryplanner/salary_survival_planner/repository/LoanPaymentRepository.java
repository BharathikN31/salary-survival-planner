
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.LoanPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanPaymentRepository
        extends JpaRepository<LoanPayment, Long> {

    List<LoanPayment> findByLoanIdOrderByPaymentDateDesc(
            Long loanId
    );

    List<LoanPayment> findByLoanIdAndUserIdOrderByPaymentDateDesc(
            Long loanId,
            Long userId
    );

    Optional<LoanPayment> findByIdAndUserId(
            Long id,
            Long userId
    );

    List<LoanPayment> findByEmiScheduleIdAndUserId(
            Long emiScheduleId,
            Long userId
    );

    List<LoanPayment> findByUserIdAndPaymentDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    boolean existsByEmiScheduleIdAndUserId(
            Long emiScheduleId,
            Long userId
    );
}
