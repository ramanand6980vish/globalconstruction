CREATE TABLE auth_user (
    user_id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    company_id VARCHAR(30) DEFAULT NULL,
    employee_id VARCHAR(36) DEFAULT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    account_non_locked BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id),
    UNIQUE KEY uk_auth_user_username (username),
    UNIQUE KEY uk_auth_user_email (email),
    KEY idx_auth_user_company (company_id),
    KEY idx_auth_user_employee (employee_id)
);

CREATE TABLE auth_role (
    role_id BIGINT NOT NULL AUTO_INCREMENT,
    role_name VARCHAR(40) NOT NULL,
    description VARCHAR(200),

    PRIMARY KEY (role_id),
    UNIQUE KEY uk_auth_role_name (role_name)
);

CREATE TABLE auth_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,

    PRIMARY KEY (user_id, role_id),

    CONSTRAINT fk_auth_user_role_user
        FOREIGN KEY (user_id)
        REFERENCES auth_user(user_id),

    CONSTRAINT fk_auth_user_role_role
        FOREIGN KEY (role_id)
        REFERENCES auth_role(role_id)
);

CREATE TABLE auth_refresh_token (
    token_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (token_id),
    UNIQUE KEY uk_auth_refresh_hash (token_hash),
    KEY idx_auth_refresh_user (user_id),

    CONSTRAINT fk_auth_refresh_user
        FOREIGN KEY (user_id)
        REFERENCES auth_user(user_id)
);

INSERT INTO auth_role (role_name, description) VALUES
('ADMIN', 'Full system administration'),
('HR', 'Human resources management'),
('ACCOUNTANT', 'Financial and payroll operations'),
('SUPERVISOR', 'Site supervision and attendance'),
('EMPLOYEE', 'Employee self-service'),
('USER', 'General limited access');