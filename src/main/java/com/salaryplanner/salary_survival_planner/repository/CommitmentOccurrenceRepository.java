
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.CommitmentOccurrence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CommitmentOccurrenceRepository
        extends JpaRepository<CommitmentOccurrence, Long> {

    List<CommitmentOccurrence>
    findByUserIdOrderByDueDateAsc(Long userId);

    Optional<CommitmentOccurrence> findByIdAndUserId(
            Long id,
            Long userId
    );

    List<CommitmentOccurrence> findByCommitmentIdAndUserIdOrderByDueDateAsc(
            Long commitmentId,
            Long userId
    );

    List<CommitmentOccurrence> findBySalaryCycleIdAndUserId(
            Long salaryCycleId,
            Long userId
    );

    List<CommitmentOccurrence>
    findByUserIdAndDueDateBetweenOrderByDueDateAsc(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<CommitmentOccurrence> findByUserIdAndStatus(
            Long userId,
            String status
    );

    Optional<CommitmentOccurrence> findByCommitmentIdAndDueDateAndUserId(
            Long commitmentId,
            LocalDate dueDate,
            Long userId
    );

    boolean existsByCommitmentIdAndDueDateAndUserId(
            Long commitmentId,
            LocalDate dueDate,
            Long userId
    );
}
