
ALTER TABLE payroll_run
    MODIFY company_id VARCHAR(30) NOT NULL,
    MODIFY payroll_month INT NOT NULL,
    MODIFY payroll_year INT NOT NULL;

ALTER TABLE payroll_run
    ADD CONSTRAINT uk_payroll_company_period
    UNIQUE (company_id, payroll_month, payroll_year);

ALTER TABLE payroll_detail
    MODIFY payroll_run_id VARCHAR(255) NOT NULL,
    MODIFY employee_id VARCHAR(36) NOT NULL;

ALTER TABLE payroll_detail
    ADD CONSTRAINT uk_payroll_run_employee
    UNIQUE (payroll_run_id, employee_id);
