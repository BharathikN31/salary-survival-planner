
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.SavingsGoal;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.SavingsGoalRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SavingsGoalService {

    @Autowired
    private SavingsGoalRepository savingsGoalRepository;

    @Autowired
    private CurrentUserService currentUserService;

    // Add savings goal
    public SavingsGoal addSavingsGoal(SavingsGoal newGoal) {

        Long userId = currentUserService.getCurrentUserId();

        // Always create a new record
        newGoal.setId(null);

        // Assign authenticated user's ID
        newGoal.setUserId(userId);

        // Initial invested amount must always be zero
        newGoal.setInvestedAmount(BigDecimal.ZERO);

        return savingsGoalRepository.save(newGoal);
    }

    // Get savings goal by ID
    public SavingsGoal getSavingsGoalById(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        return savingsGoalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Savings goal not found with ID: " + id
                ));
    }

    // Get all savings goals
    public List<SavingsGoal> getAllSavingsGoals() {

        Long userId = currentUserService.getCurrentUserId();

        return savingsGoalRepository.findByUserId(userId);
    }

    // Update savings goal
    public SavingsGoal updateSavingsGoal(
            Long id,
            SavingsGoal modifyGoal) {

        SavingsGoal existingGoal = getSavingsGoalById(id);

        existingGoal.setName(modifyGoal.getName());
        existingGoal.setTotalAmount(modifyGoal.getTotalAmount());
        existingGoal.setTargetDate(modifyGoal.getTargetDate());

        // Preserve invested amount
        // Investments should be managed separately

        return savingsGoalRepository.save(existingGoal);
    }

    // Delete savings goal
    public void deleteSavingsGoal(Long id) {

        SavingsGoal existingGoal = getSavingsGoalById(id);

        savingsGoalRepository.delete(existingGoal);
    }
}
