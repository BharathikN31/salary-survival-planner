
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.SalaryCycle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalaryCycleRepository
        extends JpaRepository<SalaryCycle, Long> {

    List<SalaryCycle> findByUserIdOrderByStartDateDesc(Long userId);

    Optional<SalaryCycle> findByIdAndUserId(
            Long id,
            Long userId
    );

    Optional<SalaryCycle> findBySalaryIdAndUserId(
            Long salaryId,
            Long userId
    );

    Optional<SalaryCycle> findFirstByUserIdAndStatusOrderByStartDateDesc(
            Long userId,
            String status
    );

    List<SalaryCycle> findByUserIdAndStatus(
            Long userId,
            String status
    );

    boolean existsBySalaryIdAndUserId(
            Long salaryId,
            Long userId
    );
}
