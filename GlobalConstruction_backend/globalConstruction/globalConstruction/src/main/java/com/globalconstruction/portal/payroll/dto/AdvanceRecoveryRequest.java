
package com.globalconstruction.portal.payroll.dto;

import java.math.BigDecimal;

public record AdvanceRecoveryRequest(
    String advanceId,
    String employeeId,
    String companyId,
    Integer payrollMonth,
    Integer payrollYear,
    BigDecimal recoveryAmount
) {}
