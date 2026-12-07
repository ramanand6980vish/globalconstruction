CREATE TABLE employee_salary (
    salary_id VARCHAR(40) NOT NULL,
    company_id VARCHAR(30) NOT NULL,
    employee_id VARCHAR(36) NOT NULL,

    basic_salary DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    allowances DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fixed_bonus DECIMAL(12,2) NOT NULL DEFAULT 0.00,

    effective_from DATE NOT NULL,
    effective_to DATE DEFAULT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (salary_id),

    KEY idx_salary_employee (employee_id),
    KEY idx_salary_company (company_id),
    KEY idx_salary_effective (effective_from, effective_to),

    CONSTRAINT fk_salary_employee
        FOREIGN KEY (employee_id)
        REFERENCES employee(employee_id),

    CONSTRAINT fk_salary_company
        FOREIGN KEY (company_id)
        REFERENCES company(company_id)
);