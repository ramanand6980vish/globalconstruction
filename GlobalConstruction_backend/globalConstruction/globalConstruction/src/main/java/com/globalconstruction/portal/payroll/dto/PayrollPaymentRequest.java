
package com.globalconstruction.portal.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PayrollPaymentRequest(
    String payrollDetailId,
    LocalDate paymentDate,
    String paymentMethod,
    BigDecimal amount,
    String bankReference,
    String transactionReference,
    String remarks
) {}
