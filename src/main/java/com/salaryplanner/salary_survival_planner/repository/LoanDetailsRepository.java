
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.LoanDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface LoanDetailsRepository
        extends JpaRepository<LoanDetails, Long> {

    List<LoanDetails> findByUserId(Long userId);

    List<LoanDetails> findByUserIdAndStatus(
            Long userId,
            String status
    );

    Optional<LoanDetails> findByIdAndUserId(
            Long id,
            Long userId
    );

    Optional<LoanDetails> findByCommitmentIdAndUserId(
            Long commitmentId,
            Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT l FROM LoanDetails l
        WHERE l.id = :id AND l.userId = :userId
        """)
    Optional<LoanDetails> findByIdAndUserIdForUpdate(
            @Param("id") Long id,
            @Param("userId") Long userId
    );
}
