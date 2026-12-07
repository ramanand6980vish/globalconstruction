
package com.globalconstruction.portal.payroll.batch;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.jdbc.core.JdbcTemplate;

public class PayrollEmployeeWriter implements ItemWriter<PayrollDetailRow> {

    private final JdbcTemplate jdbcTemplate;
    private final String payrollRunId;
    private final int payrollMonth;
    private final int payrollYear;

    public PayrollEmployeeWriter(
            JdbcTemplate jdbcTemplate,
            String payrollRunId,
            int payrollMonth,
            int payrollYear) {

        this.jdbcTemplate = jdbcTemplate;
        this.payrollRunId = payrollRunId;
        this.payrollMonth = payrollMonth;
        this.payrollYear = payrollYear;
    }

    @Override
    public void write(Chunk<? extends PayrollDetailRow> chunk) {

        List<? extends PayrollDetailRow> rows = chunk.getItems();

        for (PayrollDetailRow row : rows) {

            jdbcTemplate.update(
                """
                INSERT INTO payroll_detail (
                    payroll_detail_id,
                    payroll_run_id,
                    employee_id,
                    working_days,
                    present_days,
                    absent_days,
                    half_days,
                    leave_days,
                    holiday_days,
                    basic_amount,
                    wage_amount,
                    overtime_amount,
                    bonus_amount,
                    gross_amount,
                    pf_employee,
                    esic_employee,
                    advance_recovery,
                    other_deductions,
                    total_deductions,
                    net_payable,
                    status,
                    created_at,
                    updated_at
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?, ?, ?, ?, ?, 'CALCULATED', NOW(), NOW()
                )
                """,
                row.payrollDetailId(),
                payrollRunId,
                row.employeeId(),
                row.workingDays(),
                row.presentDays(),
                row.absentDays(),
                row.halfDays(),
                row.leaveDays(),
                row.holidayDays(),
                row.basicAmount(),
                row.wageAmount(),
                row.overtimeAmount(),
                row.bonusAmount(),
                row.grossAmount(),
                row.pfEmployee(),
                row.esicEmployee(),
                row.advanceRecovery(),
                row.otherDeductions(),
                row.totalDeductions(),
                row.netPayable()
            );

            if (row.advanceRecovery().signum() > 0) {
                jdbcTemplate.update(
                    """
                    UPDATE advance_recovery_schedule
                    SET status = 'RECOVERED',
                        payroll_detail_id = ?,
                        updated_at = NOW()
                    WHERE employee_id = ?
                      AND payroll_month = ?
                      AND payroll_year = ?
                      AND status = 'SCHEDULED'
                    """,
                    row.payrollDetailId(),
                    row.employeeId(),
                    payrollMonth,
                    payrollYear
                );
            }
        }
    }
}
