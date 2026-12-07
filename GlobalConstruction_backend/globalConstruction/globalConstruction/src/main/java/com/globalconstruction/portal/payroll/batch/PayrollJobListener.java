
package com.globalconstruction.portal.payroll.batch;

 import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.jdbc.core.JdbcTemplate;

public class PayrollJobListener implements JobExecutionListener {

    private final JdbcTemplate jdbcTemplate;

    public PayrollJobListener(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void afterJob(JobExecution jobExecution) {

        String runId = jobExecution.getJobParameters()
                .getString("runId");

        if (runId == null) {
            return;
        }

        if (jobExecution.getStatus().isUnsuccessful()) {

            jdbcTemplate.update(
                """
                UPDATE payroll_run
                SET status = 'FAILED',
                    updated_at = NOW()
                WHERE payroll_run_id = ?
                """,
                runId
            );

            return;
        }

        jdbcTemplate.update(
            """
            UPDATE payroll_run pr
            SET
                status = 'CALCULATED',
                total_employees = (
                    SELECT COUNT(*)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_gross = (
                    SELECT COALESCE(SUM(gross_amount), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_pf = (
                    SELECT COALESCE(SUM(pf_employee), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_esic = (
                    SELECT COALESCE(SUM(esic_employee), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_advance = (
                    SELECT COALESCE(SUM(advance_recovery), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_deductions = (
                    SELECT COALESCE(SUM(total_deductions), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                total_net_payable = (
                    SELECT COALESCE(SUM(net_payable), 0)
                    FROM payroll_detail pd
                    WHERE pd.payroll_run_id = pr.payroll_run_id
                ),
                calculated_at = NOW(),
                updated_at = NOW()
            WHERE pr.payroll_run_id = ?
            """,
            runId
        );
    }
}
