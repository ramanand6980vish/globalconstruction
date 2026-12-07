
package com.globalconstruction.portal.payroll.dto;

public record PayrollRunRequest(
    String companyId,
    Integer payrollMonth,
    Integer payrollYear
) {}
