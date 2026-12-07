
package com.globalconstruction.portal.payroll.batch;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.jdbc.core.JdbcTemplate;

import com.globalconstruction.portal.common.id.IdGeneratorService;

public class PayrollEmployeeProcessor
        implements ItemProcessor<String, PayrollDetailRow> {

    private final JdbcTemplate jdbcTemplate;
    private final IdGeneratorService idGeneratorService;

    private final String companyId;
    private final String payrollRunId;
    private final LocalDate periodStart;
    private final LocalDate periodEnd;
    private final String attendanceApprovalStatus;

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    public PayrollEmployeeProcessor(
            JdbcTemplate jdbcTemplate,
            IdGeneratorService idGeneratorService,
            String companyId,
            String payrollRunId,
            LocalDate periodStart,
            LocalDate periodEnd,
            String attendanceApprovalStatus) {

        this.jdbcTemplate = jdbcTemplate;
        this.idGeneratorService = idGeneratorService;
        this.companyId = companyId;
        this.payrollRunId = payrollRunId;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.attendanceApprovalStatus = attendanceApprovalStatus;
    }

    @Override
    public PayrollDetailRow process(String employeeId) {

        Map<String, Object> employee = jdbcTemplate.queryForMap(
            """
            SELECT joining_date, termination_date
            FROM employee
            WHERE employee_id = ?
              AND company_id = ?
            """,
            employeeId, companyId
        );

        LocalDate joiningDate = toLocalDate(employee.get("joining_date"));
        LocalDate terminationDate = toLocalDate(employee.get("termination_date"));

        LocalDate activeStart = joiningDate != null
                && joiningDate.isAfter(periodStart)
                ? joiningDate : periodStart;

        LocalDate activeEnd = terminationDate != null
                && terminationDate.isBefore(periodEnd)
                ? terminationDate : periodEnd;

        if (activeStart.isAfter(activeEnd)) {
            return null;
        }

        // Initial version requires one salary structure to cover
        // the complete active payroll period.
        List<Map<String, Object>> salaries = jdbcTemplate.queryForList(
            """
            SELECT basic_salary, allowances, fixed_bonus
            FROM employee_salary
            WHERE employee_id = ?
              AND company_id = ?
              AND status = 'ACTIVE'
              AND effective_from <= ?
              AND (effective_to IS NULL OR effective_to >= ?)
            ORDER BY effective_from DESC
            LIMIT 1
            """,
            employeeId, companyId,
            Date.valueOf(activeStart),
            Date.valueOf(activeEnd)
        );

        if (salaries.isEmpty()) {
            throw new IllegalStateException(
                "No active salary covering payroll period for employee: "
                + employeeId
            );
        }

        Map<String, Object> salary = salaries.get(0);

        BigDecimal basicSalary = decimal(salary.get("basic_salary"));
        BigDecimal allowances = decimal(salary.get("allowances"));
        BigDecimal fixedBonus = decimal(salary.get("fixed_bonus"));

        // Company-wide paid festival holidays.
        List<Date> holidayRows = jdbcTemplate.query(
            """
            SELECT holiday_date
            FROM company_holiday
            WHERE company_id = ?
              AND status = 'ACTIVE'
              AND is_paid = TRUE
              AND holiday_date BETWEEN ? AND ?
            """,
            (rs, rowNum) -> rs.getDate("holiday_date"),
            companyId,
            Date.valueOf(activeStart),
            Date.valueOf(activeEnd)
        );

        Set<LocalDate> paidHolidays = new HashSet<>();
        for (Date holiday : holidayRows) {
            paidHolidays.add(holiday.toLocalDate());
        }

        int workingDays = 0;
        int holidayDays = 0;

        for (LocalDate date = activeStart;
             !date.isAfter(activeEnd);
             date = date.plusDays(1)) {

            // Sunday is weekly off.
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }

            if (paidHolidays.contains(date)) {
                holidayDays++;
                continue;
            }

            workingDays++;
        }

        if (workingDays == 0) {
            throw new IllegalStateException(
                "No working days for employee: " + employeeId
            );
        }

        List<Map<String, Object>> attendanceRows =
            jdbcTemplate.queryForList(
                """
                SELECT attendance_status, leave_paid
                FROM attendance
                WHERE employee_id = ?
                  AND attendance_date BETWEEN ? AND ?
                  AND status = ?
                """,
                employeeId,
                Date.valueOf(activeStart),
                Date.valueOf(activeEnd),
                attendanceApprovalStatus
            );

        BigDecimal presentDays = ZERO;
        BigDecimal halfDays = ZERO;
        BigDecimal leaveDays = ZERO;
        BigDecimal paidLeaveDays = ZERO;

        for (Map<String, Object> row : attendanceRows) {

            String attendanceStatus =
                String.valueOf(row.get("attendance_status"))
                    .toUpperCase();

            switch (attendanceStatus) {

                case "PRESENT" ->
                    presentDays = presentDays.add(BigDecimal.ONE);

                case "HALF_DAY" ->
                    halfDays = halfDays.add(BigDecimal.ONE);

                case "LEAVE" -> {
                    leaveDays = leaveDays.add(BigDecimal.ONE);

                    Object leavePaid = row.get("leave_paid");

                    if (Boolean.TRUE.equals(leavePaid)) {
                        paidLeaveDays =
                            paidLeaveDays.add(BigDecimal.ONE);
                    } else if (leavePaid == null) {
                        throw new IllegalStateException(
                            "Admin has not decided paid/unpaid leave for "
                            + employeeId
                        );
                    }
                }

                case "ABSENT" -> {
                    // No paid day.
                }

                default -> throw new IllegalStateException(
                    "Unknown attendance status: " + attendanceStatus
                    + " for employee " + employeeId
                );
            }
        }

        BigDecimal paidDays = presentDays
            .add(halfDays.multiply(new BigDecimal("0.5")))
            .add(paidLeaveDays);

        if (paidDays.compareTo(BigDecimal.valueOf(workingDays)) > 0) {
            throw new IllegalStateException(
                "Paid days exceed working days for employee: " + employeeId
            );
        }

        BigDecimal denominator = BigDecimal.valueOf(workingDays);

        BigDecimal basicAmount = basicSalary
            .multiply(paidDays)
            .divide(denominator, 2, RoundingMode.HALF_UP);

        // Wage amount includes basic salary + fixed allowances.
        BigDecimal wageAmount = basicSalary.add(allowances)
            .multiply(paidDays)
            .divide(denominator, 2, RoundingMode.HALF_UP);

        BigDecimal bonusAmount = fixedBonus
            .multiply(paidDays)
            .divide(denominator, 2, RoundingMode.HALF_UP);

        // Overtime, PF and ESIC are zero until their rules are configured.
        BigDecimal overtimeAmount = ZERO;
        BigDecimal pfEmployee = ZERO;
        BigDecimal esicEmployee = ZERO;
        BigDecimal otherDeductions = ZERO;

        BigDecimal grossAmount = wageAmount
            .add(overtimeAmount)
            .add(bonusAmount);

        BigDecimal advanceRecovery = getAdvanceRecovery(employeeId);

        if (advanceRecovery.compareTo(grossAmount) > 0) {
            throw new IllegalStateException(
                "Advance recovery exceeds gross salary for employee: "
                + employeeId
            );
        }

        BigDecimal totalDeductions = pfEmployee
            .add(esicEmployee)
            .add(advanceRecovery)
            .add(otherDeductions);

        BigDecimal netPayable = grossAmount.subtract(totalDeductions);

        BigDecimal absentDays = BigDecimal.valueOf(workingDays)
            .subtract(presentDays)
            .subtract(halfDays)
            .subtract(leaveDays);

        if (absentDays.compareTo(ZERO) < 0) {
            absentDays = ZERO;
        }

        return new PayrollDetailRow(
            idGeneratorService.generateId("PAY"),
            payrollRunId,
            employeeId,
            BigDecimal.valueOf(workingDays),
            presentDays,
            absentDays,
            halfDays,
            leaveDays,
            BigDecimal.valueOf(holidayDays),
            basicAmount,
            wageAmount,
            overtimeAmount,
            bonusAmount,
            grossAmount,
            pfEmployee,
            esicEmployee,
            advanceRecovery,
            otherDeductions,
            totalDeductions,
            netPayable
        );
    }

    private BigDecimal getAdvanceRecovery(String employeeId) {

        return jdbcTemplate.queryForObject(
            """
            SELECT COALESCE(SUM(
                LEAST(
                    r.recovery_amount,
                    GREATEST(
                        a.amount_approved -
                        COALESCE((
                            SELECT SUM(r2.recovery_amount)
                            FROM advance_recovery_schedule r2
                            WHERE r2.advance_id = r.advance_id
                              AND r2.status = 'RECOVERED'
                        ), 0),
                        0
                    )
                )
            ), 0)
            FROM advance_recovery_schedule r
            JOIN advance a ON a.advance_id = r.advance_id
            WHERE r.employee_id = ?
              AND r.company_id = ?
              AND r.payroll_month = ?
              AND r.payroll_year = ?
              AND r.status = 'SCHEDULED'
              AND a.status = 'APPROVED'
            """,
            BigDecimal.class,
            employeeId,
            companyId,
            periodStart.getMonthValue(),
            periodStart.getYear()
        );
    }

    private BigDecimal decimal(Object value) {
        if (value == null) return ZERO;
        return new BigDecimal(value.toString());
    }

    private LocalDate toLocalDate(Object value) {
        if (value == null) return null;
        if (value instanceof Date date) return date.toLocalDate();
        if (value instanceof LocalDate date) return date;
        return LocalDate.parse(value.toString());
    }
}
