
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.BankTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, Long> {

    List<BankTransaction> findByUserIdOrderByTransactionDateDesc(
            Long userId
    );

    Optional<BankTransaction> findByIdAndUserId(
            Long id,
            Long userId
    );

    List<BankTransaction> findByBankAccountIdAndUserIdOrderByTransactionDateDesc(
            Long bankAccountId,
            Long userId
    );

    List<BankTransaction> findByUserIdAndTransactionDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<BankTransaction> findByUserIdAndSourceTypeAndSourceId(
            Long userId,
            String sourceType,
            Long sourceId
    );

    Optional<BankTransaction>
    findFirstByUserIdAndSourceTypeAndSourceIdAndReversesTransactionIdIsNull(
            Long userId,
            String sourceType,
            Long sourceId
    );

    Optional<BankTransaction> findByReversesTransactionId(
            Long reversesTransactionId
    );

    boolean existsByReversesTransactionId(Long reversesTransactionId);
}
