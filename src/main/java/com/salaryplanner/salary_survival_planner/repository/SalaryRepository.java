
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.Salary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SalaryRepository extends JpaRepository<Salary, Long> {

    List<Salary> findByUserId(Long userId);

    Optional<Salary> findByIdAndUserId(Long id, Long userId);

    Optional<Salary> findFirstByUserIdOrderBySalaryDateDesc(Long userId);

    List<Salary> findByUserIdOrderBySalaryDateAsc(Long userId);

    List<Salary> findByUserIdAndSalaryDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    boolean existsByUserIdAndSalaryDate(
            Long userId,
            LocalDate salaryDate
    );
}
