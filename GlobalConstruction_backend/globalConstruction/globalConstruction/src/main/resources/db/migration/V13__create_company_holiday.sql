CREATE TABLE company_holiday (
    holiday_id VARCHAR(40) NOT NULL,
    company_id VARCHAR(30) NOT NULL,
    site_id VARCHAR(30) DEFAULT NULL,

    holiday_name VARCHAR(150) NOT NULL,
    holiday_date DATE NOT NULL,

    is_paid BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (holiday_id),

    KEY idx_holiday_company_date (company_id, holiday_date),
    KEY idx_holiday_site (site_id),

    CONSTRAINT fk_holiday_company
        FOREIGN KEY (company_id)
        REFERENCES company(company_id),

    CONSTRAINT fk_holiday_site
        FOREIGN KEY (site_id)
        REFERENCES site(site_id)
);