
package com.globalconstruction.portal.payroll.batch;

import java.math.BigDecimal;

public record PayrollDetailRow(
    String payrollDetailId,
    String payrollRunId,
    String employeeId,
    BigDecimal workingDays,
    BigDecimal presentDays,
    BigDecimal absentDays,
    BigDecimal halfDays,
    BigDecimal leaveDays,
    BigDecimal holidayDays,
    BigDecimal basicAmount,
    BigDecimal wageAmount,
    BigDecimal overtimeAmount,
    BigDecimal bonusAmount,
    BigDecimal grossAmount,
    BigDecimal pfEmployee,
    BigDecimal esicEmployee,
    BigDecimal advanceRecovery,
    BigDecimal otherDeductions,
    BigDecimal totalDeductions,
    BigDecimal netPayable
) {}
