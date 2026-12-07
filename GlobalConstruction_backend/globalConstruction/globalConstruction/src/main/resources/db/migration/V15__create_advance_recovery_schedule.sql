CREATE TABLE advance_recovery_schedule (
    recovery_id VARCHAR(40) NOT NULL,

    advance_id VARCHAR(36) NOT NULL,
    company_id VARCHAR(30) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,

    payroll_month INT NOT NULL,
    payroll_year INT NOT NULL,

    recovery_amount DECIMAL(10,2) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',

    payroll_detail_id VARCHAR(255) DEFAULT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (recovery_id),

    UNIQUE KEY uk_advance_month (
        advance_id,
        payroll_month,
        payroll_year
    ),

    KEY idx_recovery_employee_period (
        employee_id,
        payroll_year,
        payroll_month
    ),

    KEY idx_recovery_payroll_detail (payroll_detail_id),

    CONSTRAINT fk_recovery_advance
        FOREIGN KEY (advance_id)
        REFERENCES `advance`(advance_id),

    CONSTRAINT fk_recovery_company
        FOREIGN KEY (company_id)
        REFERENCES company(company_id),

    CONSTRAINT fk_recovery_employee
        FOREIGN KEY (employee_id)
        REFERENCES employee(employee_id),

    CONSTRAINT fk_recovery_payroll_detail
        FOREIGN KEY (payroll_detail_id)
        REFERENCES payroll_detail(payroll_detail_id)
);