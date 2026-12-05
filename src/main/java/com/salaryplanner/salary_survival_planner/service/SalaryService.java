
package com.salaryplanner.salary_survival_planner.service;

import com.salaryplanner.salary_survival_planner.entity.Salary;
import com.salaryplanner.salary_survival_planner.exception.ResourceNotFoundException;
import com.salaryplanner.salary_survival_planner.repository.SalaryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
public class SalaryService {

    private final SalaryRepository salaryRepository;
    private final CurrentUserService currentUserService;
    private final BankLedgerService bankLedgerService;

    public SalaryService(
            SalaryRepository salaryRepository,
            CurrentUserService currentUserService,
            BankLedgerService bankLedgerService) {

        this.salaryRepository = salaryRepository;
        this.currentUserService = currentUserService;
        this.bankLedgerService = bankLedgerService;
    }

    @Transactional
    public Salary addSalary(Salary newSalary) {

        Long userId = currentUserService.getCurrentUserId();

        if (newSalary.getBankAccountId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select the bank account receiving salary"
            );
        }

        if (salaryRepository.existsByUserIdAndSalaryDate(
                userId, newSalary.getSalaryDate())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Salary is already recorded for this date"
            );
        }

        newSalary.setId(null);
        newSalary.setUserId(userId);

        Salary savedSalary = salaryRepository.save(newSalary);

        bankLedgerService.recordCredit(
                savedSalary.getBankAccountId(),
                savedSalary.getAmount(),
                savedSalary.getSalaryDate(),
                "SALARY",
                savedSalary.getId(),
                "Salary credited"
        );

        return savedSalary;
    }

    public Salary getSalaryById(Long id) {

        Long userId = currentUserService.getCurrentUserId();

        return salaryRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary not found with ID: " + id
                ));
    }

    public List<Salary> getAllSalaries() {

        Long userId = currentUserService.getCurrentUserId();

        return salaryRepository.findByUserId(userId);
    }

    @Transactional
    public void deleteSalary(Long id) {

        Salary salary = getSalaryById(id);

        if (salary.getBankAccountId() != null) {
            bankLedgerService.reverseSourceMovement(
                    "SALARY",
                    salary.getId()
            );
        }

        salaryRepository.delete(salary);
    }
}
