
package com.globalconstruction.portal.payroll.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.globalconstruction.portal.common.id.IdGeneratorService;
import com.globalconstruction.portal.payroll.dto.AdvanceRecoveryRequest;
import com.globalconstruction.portal.payroll.dto.HolidayRequest;
import com.globalconstruction.portal.payroll.dto.PayrollRunRequest;
import com.globalconstruction.portal.payroll.dto.SalaryRequest;

@Service
public class PayrollService {

    private final JdbcTemplate jdbc;
    private final IdGeneratorService idGenerator;
    private final JobLauncher jobLauncher;
    private final Job payrollJob;

    public PayrollService(
            JdbcTemplate jdbc,
            IdGeneratorService idGenerator,
            JobLauncher jobLauncher,
            Job payrollJob) {

        this.jdbc = jdbc;
        this.idGenerator = idGenerator;
        this.jobLauncher = jobLauncher;
        this.payrollJob = payrollJob;
    }

    // --------------------------------------------------
    // SALARY MASTER
    // --------------------------------------------------

    @Transactional
    public Map<String, Object> createSalary(SalaryRequest request) {

        if (request.basicSalary() == null
                || request.basicSalary().signum() < 0
                || request.allowances() == null
                || request.allowances().signum() < 0
                || request.fixedBonus() == null
                || request.fixedBonus().signum() < 0
                || request.effectiveFrom() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Salary amounts and effective date are required"
            );
        }

        if (request.effectiveTo() != null
                && request.effectiveTo().isBefore(request.effectiveFrom())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Effective-to date cannot be before effective-from date"
            );
        }

        Integer employeeExists = jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM employee
            WHERE employee_id = ?
              AND company_id = ?
            """,
            Integer.class,
            request.employeeId(),
            request.companyId()
        );

        if (employeeExists == null || employeeExists == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Employee does not belong to this company"
            );
        }

        Integer overlap = jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM employee_salary
            WHERE employee_id = ?
              AND company_id = ?
              AND status = 'ACTIVE'
              AND effective_from <= COALESCE(?, '9999-12-31')
              AND COALESCE(effective_to, '9999-12-31') >= ?
            """,
            Integer.class,
            request.employeeId(),
            request.companyId(),
            request.effectiveTo() == null
                ? null : java.sql.Date.valueOf(request.effectiveTo()),
            java.sql.Date.valueOf(request.effectiveFrom())
        );

        if (overlap != null && overlap > 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An active salary already overlaps this effective period"
            );
        }

        String salaryId = idGenerator.generateId("PAY");

        jdbc.update(
            """
            INSERT INTO employee_salary (
                salary_id, company_id, employee_id,
                basic_salary, allowances, fixed_bonus,
                effective_from, effective_to, status,
                created_at, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', NOW(), NOW())
            """,
            salaryId,
            request.companyId(),
            request.employeeId(),
            request.basicSalary(),
            request.allowances(),
            request.fixedBonus(),
            request.effectiveFrom(),
            request.effectiveTo()
        );

        return Map.of(
            "message", "Salary structure created",
            "salaryId", salaryId
        );
    }

    public List<Map<String, Object>> getEmployeeSalaries(String employeeId) {

        return jdbc.queryForList(
            """
            SELECT *
            FROM employee_salary
            WHERE employee_id = ?
            ORDER BY effective_from DESC
            """,
            employeeId
        );
    }

    // --------------------------------------------------
    // COMPANY HOLIDAYS
    // --------------------------------------------------

    @Transactional
    public Map<String, Object> createHoliday(HolidayRequest request) {

        if (request.companyId() == null
                || request.holidayName() == null
                || request.holidayDate() == null
                || request.paid() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Company, holiday name, date and paid flag are required"
            );
        }

        String holidayId = idGenerator.generateId("PAY");

        jdbc.update(
            """
            INSERT INTO company_holiday (
                holiday_id, company_id, holiday_name,
                holiday_date, is_paid, status,
                created_at, updated_at
            )
            VALUES (?, ?, ?, ?, ?, 'ACTIVE', NOW(), NOW())
            """,
            holidayId,
            request.companyId(),
            request.holidayName(),
            request.holidayDate(),
            request.paid()
        );

        return Map.of(
            "message", "Holiday created",
            "holidayId", holidayId
        );
    }

    public List<Map<String, Object>> getHolidays(
            String companyId, int year) {

        return jdbc.queryForList(
            """
            SELECT *
            FROM company_holiday
            WHERE company_id = ?
              AND YEAR(holiday_date) = ?
            ORDER BY holiday_date
            """,
            companyId,
            year
        );
    }

    // --------------------------------------------------
    // LEAVE PAID / UNPAID DECISION
    // --------------------------------------------------

    @Transactional
    public Map<String, Object> updateLeaveDecision(
            String attendanceId, Boolean paid) {

        if (paid == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Paid decision must be true or false"
            );
        }

        int updated = jdbc.update(
            """
            UPDATE attendance
            SET leave_paid = ?, updated_at = NOW()
            WHERE attendance_id = ?
              AND attendance_status = 'LEAVE'
            """,
            paid,
            attendanceId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Leave attendance record not found"
            );
        }

        return Map.of(
            "message", "Leave decision updated",
            "attendanceId", attendanceId,
            "paid", paid
        );
    }

    // --------------------------------------------------
    // ADVANCE RECOVERY SCHEDULE
    // --------------------------------------------------

    @Transactional
    public Map<String, Object> scheduleAdvanceRecovery(
            AdvanceRecoveryRequest request) {

        if (request.recoveryAmount() == null
                || request.recoveryAmount().signum() <= 0
                || request.payrollMonth() == null
                || request.payrollMonth() < 1
                || request.payrollMonth() > 12
                || request.payrollYear() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Valid month, year and positive recovery amount are required"
            );
        }

        Map<String, Object> advance = jdbc.queryForMap(
            """
            SELECT employee_id, company_id, amount_approved, status
            FROM advance
            WHERE advance_id = ?
            """,
            request.advanceId()
        );

        if (!request.employeeId().equals(
                String.valueOf(advance.get("employee_id")))
            || !request.companyId().equals(
                String.valueOf(advance.get("company_id")))
            || !"APPROVED".equalsIgnoreCase(
                String.valueOf(advance.get("status")))) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Advance must be approved and belong to this employee/company"
            );
        }

        BigDecimal approved = new BigDecimal(
            advance.get("amount_approved").toString()
        );

        BigDecimal alreadyScheduledOrRecovered =
            jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(recovery_amount), 0)
                FROM advance_recovery_schedule
                WHERE advance_id = ?
                  AND status IN ('SCHEDULED', 'RECOVERED')
                """,
                BigDecimal.class,
                request.advanceId()
            );

        if (alreadyScheduledOrRecovered == null) {
            alreadyScheduledOrRecovered = BigDecimal.ZERO;
        }

        BigDecimal remaining =
            approved.subtract(alreadyScheduledOrRecovered);

        if (request.recoveryAmount().compareTo(remaining) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Recovery amount exceeds the remaining approved advance"
            );
        }

        String recoveryId = idGenerator.generateId("PAY");

        jdbc.update(
            """
            INSERT INTO advance_recovery_schedule (
                recovery_id, advance_id, company_id, employee_id,
                payroll_month, payroll_year, recovery_amount,
                status, created_at, updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, 'SCHEDULED', NOW(), NOW())
            """,
            recoveryId,
            request.advanceId(),
            request.companyId(),
            request.employeeId(),
            request.payrollMonth(),
            request.payrollYear(),
            request.recoveryAmount()
        );

        return Map.of(
            "message", "Advance recovery scheduled",
            "recoveryId", recoveryId
        );
    }

    // --------------------------------------------------
    // START PAYROLL BATCH JOB
    // --------------------------------------------------

    public Map<String, Object> startPayroll(PayrollRunRequest request)
            throws Exception {

        if (request.companyId() == null
                || request.payrollMonth() == null
                || request.payrollMonth() < 1
                || request.payrollMonth() > 12
                || request.payrollYear() == null
                || request.payrollYear() < 2000) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Valid company, payroll month and year are required"
            );
        }

        YearMonth yearMonth = YearMonth.of(
            request.payrollYear(),
            request.payrollMonth()
        );

        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        Integer existing = jdbc.queryForObject(
            """
            SELECT COUNT(*)
            FROM payroll_run
            WHERE company_id = ?
              AND payroll_month = ?
              AND payroll_year = ?
              AND status IN ('CALCULATING', 'CALCULATED',
                             'APPROVED', 'FINALIZED')
            """,
            Integer.class,
            request.companyId(),
            request.payrollMonth(),
            request.payrollYear()
        );

        if (existing != null && existing > 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Payroll already exists for this company and month"
            );
        }

        String runId = idGenerator.generateId("PAY");

        jdbc.update(
            """
            INSERT INTO payroll_run (
                payroll_run_id,
                company_id,
                payroll_month,
                payroll_year,
                period_start,
                period_end,
                status,
                total_employees,
                total_gross,
                total_pf,
                total_esic,
                total_advance,
                total_deductions,
                total_net_payable,
                created_at,
                updated_at
            )
            VALUES (?, ?, ?, ?, ?, ?, 'CALCULATING',
                    0, 0, 0, 0, 0, 0, 0, NOW(), NOW())
            """,
            runId,
            request.companyId(),
            request.payrollMonth(),
            request.payrollYear(),
            start,
            end
        );

        JobParameters parameters = new JobParametersBuilder()
            .addString("runId", runId)
            .addString("companyId", request.companyId())
            .addString("periodStart", start.toString())
            .addString("periodEnd", end.toString())
            .addLong("payrollMonth", request.payrollMonth().longValue())
            .addLong("payrollYear", request.payrollYear().longValue())
            .addLong("startedAt", System.currentTimeMillis())
            .toJobParameters();

        JobExecution execution =
            jobLauncher.run(payrollJob, parameters);

        return Map.of(
            "message", "Payroll batch submitted",
            "payrollRunId", runId,
            "batchExecutionId", execution.getId(),
            "batchStatus", execution.getStatus().toString()
        );
    }

    // --------------------------------------------------
    // VIEW PAYROLL
    // --------------------------------------------------

    public Map<String, Object> getPayrollRun(String runId) {

        try {
            return jdbc.queryForMap(
                """
                SELECT *
                FROM payroll_run
                WHERE payroll_run_id = ?
                """,
                runId
            );
        } catch (org.springframework.dao.EmptyResultDataAccessException ex) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Payroll run not found"
            );
        }
    }

    public List<Map<String, Object>> getPayrollDetails(String runId) {

        return jdbc.queryForList(
            """
            SELECT pd.*, e.employee_code,
                   e.first_name, e.middle_name, e.last_name
            FROM payroll_detail pd
            JOIN employee e ON e.employee_id = pd.employee_id
            WHERE pd.payroll_run_id = ?
            ORDER BY e.employee_code
            """,
            runId
        );
    }

    // --------------------------------------------------
    // APPROVE / FINALIZE
    // --------------------------------------------------

    @Transactional
    public Map<String, Object> approvePayroll(String runId) {

        int updated = jdbc.update(
            """
            UPDATE payroll_run
            SET status = 'APPROVED',
                approved_at = NOW(),
                updated_at = NOW()
            WHERE payroll_run_id = ?
              AND status = 'CALCULATED'
            """,
            runId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only a calculated payroll can be approved"
            );
        }

        return Map.of("message", "Payroll approved", "runId", runId);
    }

    @Transactional
    public Map<String, Object> finalizePayroll(String runId) {

        int updated = jdbc.update(
            """
            UPDATE payroll_run
            SET status = 'FINALIZED',
                finalized_at = NOW(),
                updated_at = NOW()
            WHERE payroll_run_id = ?
              AND status = 'APPROVED'
            """,
            runId
        );

        if (updated == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only an approved payroll can be finalized"
            );
        }

        return Map.of("message", "Payroll finalized", "runId", runId);
    }

@Transactional
public Map<String, Object> recordPayment(
        com.globalconstruction.portal.payroll.dto.PayrollPaymentRequest request) {

    if (request.amount() == null
            || request.amount().signum() <= 0
            || request.paymentDate() == null
            || request.paymentMethod() == null) {

        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Payment date, method and positive amount are required"
        );
    }

    Map<String, Object> detail;

    try {
        detail = jdbc.queryForMap(
            """
            SELECT pd.net_payable, pd.payroll_run_id, pd.status,
                   pr.status AS run_status
            FROM payroll_detail pd
            JOIN payroll_run pr
              ON pr.payroll_run_id = pd.payroll_run_id
            WHERE pd.payroll_detail_id = ?
            """,
            request.payrollDetailId()
        );
    } catch (org.springframework.dao.EmptyResultDataAccessException ex) {
        throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Payroll detail not found"
        );
    }

    if (!"FINALIZED".equalsIgnoreCase(
            String.valueOf(detail.get("run_status")))) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Payroll must be finalized before payment"
        );
    }

    BigDecimal netPayable =
        new BigDecimal(detail.get("net_payable").toString());

    BigDecimal alreadyPaid = jdbc.queryForObject(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM payroll_payment
        WHERE payroll_detail_id = ?
          AND payment_status = 'SUCCESS'
        """,
        BigDecimal.class,
        request.payrollDetailId()
    );

    if (alreadyPaid == null) {
        alreadyPaid = BigDecimal.ZERO;
    }

    BigDecimal remaining = netPayable.subtract(alreadyPaid);

    if (request.amount().compareTo(remaining) > 0) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Payment exceeds the remaining payable amount"
        );
    }

    String paymentId = idGenerator.generateId("PAY");

    jdbc.update(
        """
        INSERT INTO payroll_payment (
            payment_id,
            payroll_detail_id,
            payment_date,
            payment_method,
            amount,
            bank_reference,
            transaction_reference,
            payment_status,
            remarks,
            created_at,
            updated_at
        )
        VALUES (?, ?, ?, ?, ?, ?, ?, 'SUCCESS', ?, NOW(), NOW())
        """,
        paymentId,
        request.payrollDetailId(),
        request.paymentDate(),
        request.paymentMethod(),
        request.amount(),
        request.bankReference(),
        request.transactionReference(),
        request.remarks()
    );

    BigDecimal totalPaid = alreadyPaid.add(request.amount());

    if (totalPaid.compareTo(netPayable) == 0) {
        jdbc.update(
            """
            UPDATE payroll_detail
            SET status = 'PAID', updated_at = NOW()
            WHERE payroll_detail_id = ?
            """,
            request.payrollDetailId()
        );
    } else {
        jdbc.update(
            """
            UPDATE payroll_detail
            SET status = 'PARTIALLY_PAID', updated_at = NOW()
            WHERE payroll_detail_id = ?
            """,
            request.payrollDetailId()
        );
    }

    return Map.of(
        "message", "Payment recorded",
        "paymentId", paymentId,
        "totalPaid", totalPaid,
        "remainingAmount", netPayable.subtract(totalPaid)
    );
}

}
