
package com.salaryplanner.salary_survival_planner.repository;

import com.salaryplanner.salary_survival_planner.entity.InvestmentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvestmentTransactionRepository
        extends JpaRepository<InvestmentTransaction, Long> {

    List<InvestmentTransaction> findByUserId(Long userId);

    Optional<InvestmentTransaction> findByIdAndUserId(
            Long id,
            Long userId
    );

    List<InvestmentTransaction> findByUserIdAndTransactionDateBetween(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<InvestmentTransaction> findBySavingsGoalIdAndUserId(
            Long savingsGoalId,
            Long userId
    );

    List<InvestmentTransaction> findByUserIdAndCategory(
            Long userId,
            String category
    );

    List<InvestmentTransaction> findByUserIdAndCategoryAndTransactionType(
            Long userId,
            String category,
            String transactionType
    );

    List<InvestmentTransaction> findByUserIdAndCategoryIsNull(
            Long userId
    );

    List<InvestmentTransaction>
    findByUserIdAndCategoryAndTransactionDateBetween(
            Long userId,
            String category,
            LocalDate startDate,
            LocalDate endDate
    );

    List<InvestmentTransaction> findByBankAccountIdAndUserId(
            Long bankAccountId,
            Long userId
    );
}
