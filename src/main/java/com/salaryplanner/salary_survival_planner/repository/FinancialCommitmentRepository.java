
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.FinancialCommitment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FinancialCommitmentRepository
        extends JpaRepository<FinancialCommitment, Long> {

    List<FinancialCommitment> findByUserId(Long userId);

    Optional<FinancialCommitment> findByIdAndUserId(
            Long id,
            Long userId
    );

    List<FinancialCommitment> findByUserIdAndActiveTrue(Long userId);

    List<FinancialCommitment> findByUserIdAndCommitmentType(
            Long userId,
            String commitmentType
    );

    List<FinancialCommitment> findByUserIdAndDueDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );
}
