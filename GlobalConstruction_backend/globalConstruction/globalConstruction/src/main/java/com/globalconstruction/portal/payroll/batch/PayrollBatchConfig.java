
package com.globalconstruction.portal.payroll.batch;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.batch.infrastructure.item.database.JdbcCursorItemReader;
import org.springframework.batch.infrastructure.item.database.builder.JdbcCursorItemReaderBuilder;

import org.springframework.batch.core.job.Job;import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;

import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.batch.infrastructure.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import com.globalconstruction.portal.common.id.IdGeneratorService;

@Configuration
public class PayrollBatchConfig {

	@Bean
	@StepScope
	public JdbcCursorItemReader<String> payrollEmployeeReader(DataSource dataSource,
			@Value("#{jobParameters['companyId']}") String companyId,
			@Value("#{jobParameters['periodStart']}") String start,
			@Value("#{jobParameters['periodEnd']}") String end) {

		LocalDate periodStart = LocalDate.parse(start);
		LocalDate periodEnd = LocalDate.parse(end);

		return new JdbcCursorItemReaderBuilder<String>().name("payrollEmployeeReader").dataSource(dataSource).sql("""
				SELECT employee_id
				FROM employee
				WHERE company_id = ?
				  AND status = 'ACTIVE'
				  AND (joining_date IS NULL OR joining_date <= ?)
				  AND (termination_date IS NULL OR termination_date >= ?)
				ORDER BY employee_id
				""").preparedStatementSetter(ps -> {
			ps.setString(1, companyId);
			ps.setDate(2, Date.valueOf(periodEnd));
			ps.setDate(3, Date.valueOf(periodStart));
		}).rowMapper((rs, rowNum) -> rs.getString("employee_id")).saveState(true).build();
	}

	@Bean
	@StepScope
	public PayrollEmployeeProcessor payrollEmployeeProcessor(JdbcTemplate jdbcTemplate,
			IdGeneratorService idGeneratorService, @Value("#{jobParameters['companyId']}") String companyId,
			@Value("#{jobParameters['runId']}") String runId, @Value("#{jobParameters['periodStart']}") String start,
			@Value("#{jobParameters['periodEnd']}") String end,
			@Value("${globalconstruction.payroll.attendance-record-status:APPROVED}") String approvalStatus) {

		return new PayrollEmployeeProcessor(jdbcTemplate, idGeneratorService, companyId, runId, LocalDate.parse(start),
				LocalDate.parse(end), approvalStatus);
	}

	@Bean
	@StepScope
	public PayrollEmployeeWriter payrollEmployeeWriter(JdbcTemplate jdbcTemplate,
			@Value("#{jobParameters['runId']}") String runId, @Value("#{jobParameters['payrollMonth']}") Long month,
			@Value("#{jobParameters['payrollYear']}") Long year) {

		return new PayrollEmployeeWriter(jdbcTemplate, runId, month.intValue(), year.intValue());
	}

	@Bean
	public PayrollJobListener payrollJobListener(JdbcTemplate jdbcTemplate) {
		return new PayrollJobListener(jdbcTemplate);
	}

	@Bean
	public Step payrollStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
			ItemReader<String> payrollEmployeeReader, PayrollEmployeeProcessor payrollEmployeeProcessor,
			PayrollEmployeeWriter payrollEmployeeWriter,
			@Value("${globalconstruction.payroll.chunk-size:100}") int chunkSize) {

		return new StepBuilder("payrollCalculationStep", jobRepository).<String, PayrollDetailRow>chunk(chunkSize)
				.transactionManager(transactionManager).reader(payrollEmployeeReader)
				.processor(payrollEmployeeProcessor).writer((ItemWriter<? super PayrollDetailRow>) payrollEmployeeWriter).build();
	}

	@Bean
	public Job payrollJob(JobRepository jobRepository, Step payrollStep, PayrollJobListener payrollJobListener) {

		return new JobBuilder("payrollCalculationJob", jobRepository).listener(payrollJobListener).start(payrollStep)
				.build();
	}
}
