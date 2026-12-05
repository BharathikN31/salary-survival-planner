
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.LoanEmiSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanEmiScheduleRepository
        extends JpaRepository<LoanEmiSchedule, Long> {

    List<LoanEmiSchedule> findByLoanIdOrderByInstallmentNumberAsc(
            Long loanId
    );

    List<LoanEmiSchedule> findByLoanIdAndUserIdOrderByInstallmentNumberAsc(
            Long loanId,
            Long userId
    );

    Optional<LoanEmiSchedule> findByIdAndUserId(
            Long id,
            Long userId
    );

    Optional<LoanEmiSchedule> findByLoanIdAndInstallmentNumberAndUserId(
            Long loanId,
            Integer installmentNumber,
            Long userId
    );

    List<LoanEmiSchedule> findByLoanIdAndStatusOrderByDueDateAsc(
            Long loanId,
            String status
    );

    List<LoanEmiSchedule>
    findByUserIdAndStatusAndDueDateLessThanEqualOrderByDueDateAsc(
            Long userId,
            String status,
            LocalDate date
    );

    long countByLoanIdAndUserIdAndStatus(
            Long loanId,
            Long userId,
            String status
    );

    boolean existsByLoanIdAndInstallmentNumber(
            Long loanId,
            Integer installmentNumber
    );
}
