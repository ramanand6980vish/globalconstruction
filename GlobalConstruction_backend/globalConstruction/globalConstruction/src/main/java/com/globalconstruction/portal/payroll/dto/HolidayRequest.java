
package com.globalconstruction.portal.payroll.dto;

import java.time.LocalDate;

public record HolidayRequest(
    String companyId,
    String holidayName,
    LocalDate holidayDate,
    Boolean paid
) {}
