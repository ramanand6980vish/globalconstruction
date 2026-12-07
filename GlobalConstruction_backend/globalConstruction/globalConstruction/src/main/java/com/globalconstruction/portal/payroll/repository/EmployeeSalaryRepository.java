package com.globalconstruction.portal.payroll.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.globalconstruction.portal.payroll.entity.EmployeeSalary;

@Repository
public interface EmployeeSalaryRepository
        extends JpaRepository<EmployeeSalary, String> {

    List<EmployeeSalary> findByEmployeeId(String employeeId);

    List<EmployeeSalary> findByCompanyId(String companyId);

    Optional<EmployeeSalary>
    findFirstByEmployeeIdAndStatusAndEffectiveFromLessThanEqualAndEffectiveToIsNullOrderByEffectiveFromDesc(
            String employeeId,
            String status,
            LocalDate date);

    Optional<EmployeeSalary>
    findFirstByEmployeeIdAndStatusAndEffectiveFromLessThanEqualAndEffectiveToGreaterThanEqualOrderByEffectiveFromDesc(
            String employeeId,
            String status,
            LocalDate startDate,
            LocalDate endDate);
}