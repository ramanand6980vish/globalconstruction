
package com.globalconstruction.portal.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SalaryRequest(

    @NotBlank
    @Size(max = 30)
    String companyId,

    @NotBlank
    @Size(max = 36)
    String employeeId,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal basicSalary,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal allowances,

    @NotNull
    @DecimalMin("0.00")
    BigDecimal fixedBonus,

    @NotNull
    LocalDate effectiveFrom,

    LocalDate effectiveTo

) {}
