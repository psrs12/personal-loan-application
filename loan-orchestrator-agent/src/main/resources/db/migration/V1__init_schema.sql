-- Loan Applications table
CREATE TABLE loan_applications (
    id              VARCHAR(36) PRIMARY KEY,
    applicant_id    VARCHAR(255) NOT NULL,
    state           VARCHAR(50)  NOT NULL,
    requested_amount DOUBLE PRECISION,
    currency        VARCHAR(10),
    tenure_months   INTEGER,
    kyc_result      TEXT,
    fraud_result    TEXT,
    credit_result   TEXT,
    underwriting_result TEXT,
    pricing_result  TEXT,
    error_reason    TEXT,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_loan_app_applicant ON loan_applications(applicant_id);
CREATE INDEX idx_loan_app_state ON loan_applications(state);

-- Audit Logs table
CREATE TABLE audit_logs (
    id              VARCHAR(36) PRIMARY KEY,
    application_id  VARCHAR(36) NOT NULL,
    action          VARCHAR(100) NOT NULL,
    agent           VARCHAR(50)  NOT NULL,
    from_state      VARCHAR(50),
    to_state        VARCHAR(50),
    payload         TEXT,
    performed_by    VARCHAR(100) NOT NULL,
    timestamp       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_audit_application ON audit_logs(application_id);
CREATE INDEX idx_audit_timestamp ON audit_logs(timestamp);
CREATE INDEX idx_audit_agent ON audit_logs(agent);
