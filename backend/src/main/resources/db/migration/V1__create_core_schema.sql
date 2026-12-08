-- Core schema of the Employee Access Control Auditor.
-- Application users (who log into the auditor) and employees (whose corporate access is audited)
-- are separate concepts with an optional one-to-one link through employees.user_id.

-- ---------------------------------------------------------------------------------------------
-- Application users and system roles
-- ---------------------------------------------------------------------------------------------

CREATE TABLE system_roles (
    id   UUID        PRIMARY KEY,
    name VARCHAR(32) NOT NULL,
    CONSTRAINT uq_system_roles_name UNIQUE (name)
);

INSERT INTO system_roles (id, name) VALUES
    ('00000000-0000-0000-0000-000000000001', 'ADMIN'),
    ('00000000-0000-0000-0000-000000000002', 'AUDITOR'),
    ('00000000-0000-0000-0000-000000000003', 'VIEWER');

CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- Emails are compared case-insensitively.
CREATE UNIQUE INDEX uq_users_email ON users (LOWER(email));

CREATE TABLE user_system_roles (
    user_id        UUID NOT NULL REFERENCES users (id),
    system_role_id UUID NOT NULL REFERENCES system_roles (id),
    PRIMARY KEY (user_id, system_role_id)
);

-- ---------------------------------------------------------------------------------------------
-- Organization structure
-- ---------------------------------------------------------------------------------------------

CREATE TABLE departments (
    id          UUID          PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(16)   NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_departments_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE UNIQUE INDEX uq_departments_name ON departments (LOWER(name));

CREATE TABLE employees (
    id              UUID         PRIMARY KEY,
    employee_number VARCHAR(50)  NOT NULL,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(254) NOT NULL,
    department_id   UUID         NOT NULL REFERENCES departments (id),
    job_title       VARCHAR(100) NOT NULL,
    status          VARCHAR(16)  NOT NULL,
    last_login_at   TIMESTAMPTZ,
    hired_at        DATE         NOT NULL,
    user_id         UUID         REFERENCES users (id),
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_employees_employee_number UNIQUE (employee_number),
    CONSTRAINT uq_employees_user_id UNIQUE (user_id)
);

CREATE UNIQUE INDEX uq_employees_email ON employees (LOWER(email));
CREATE INDEX ix_employees_department_id ON employees (department_id);
CREATE INDEX ix_employees_status ON employees (status);
-- Job title policies are matched case-insensitively.
CREATE INDEX ix_employees_job_title ON employees (LOWER(job_title));

-- ---------------------------------------------------------------------------------------------
-- Corporate business roles and permissions
-- ---------------------------------------------------------------------------------------------

CREATE TABLE permissions (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    resource    VARCHAR(100) NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    status      VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_permissions_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_permissions_name UNIQUE (name)
);

CREATE TABLE business_roles (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    status      VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_business_roles_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_business_roles_name UNIQUE (name)
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES business_roles (id),
    permission_id UUID NOT NULL REFERENCES permissions (id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE INDEX ix_role_permissions_permission_id ON role_permissions (permission_id);

-- ---------------------------------------------------------------------------------------------
-- Access assignments. Rows are never deleted: revocation and expiry are recorded in place.
-- ---------------------------------------------------------------------------------------------

CREATE TABLE employee_roles (
    id          UUID         PRIMARY KEY,
    employee_id UUID         NOT NULL REFERENCES employees (id),
    role_id     UUID         NOT NULL REFERENCES business_roles (id),
    status      VARCHAR(16)  NOT NULL,
    assigned_at TIMESTAMPTZ  NOT NULL,
    expires_at  TIMESTAMPTZ,
    revoked_at  TIMESTAMPTZ,
    assigned_by UUID         REFERENCES users (id),
    revoked_by  UUID         REFERENCES users (id),
    reason      VARCHAR(500),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_employee_roles_status CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    CONSTRAINT ck_employee_roles_revoked CHECK ((status = 'REVOKED') = (revoked_at IS NOT NULL)),
    CONSTRAINT ck_employee_roles_expiry CHECK (expires_at IS NULL OR expires_at > assigned_at)
);

-- At most one ACTIVE assignment of the same role per employee, also under concurrent requests.
CREATE UNIQUE INDEX uq_employee_roles_active ON employee_roles (employee_id, role_id) WHERE status = 'ACTIVE';
CREATE INDEX ix_employee_roles_employee_id ON employee_roles (employee_id);
CREATE INDEX ix_employee_roles_role_id ON employee_roles (role_id);

CREATE TABLE employee_permissions (
    id            UUID         PRIMARY KEY,
    employee_id   UUID         NOT NULL REFERENCES employees (id),
    permission_id UUID         NOT NULL REFERENCES permissions (id),
    status        VARCHAR(16)  NOT NULL,
    assigned_at   TIMESTAMPTZ  NOT NULL,
    expires_at    TIMESTAMPTZ,
    revoked_at    TIMESTAMPTZ,
    assigned_by   UUID         REFERENCES users (id),
    revoked_by    UUID         REFERENCES users (id),
    reason        VARCHAR(500),
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_employee_permissions_status CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED')),
    CONSTRAINT ck_employee_permissions_revoked CHECK ((status = 'REVOKED') = (revoked_at IS NOT NULL)),
    CONSTRAINT ck_employee_permissions_expiry CHECK (expires_at IS NULL OR expires_at > assigned_at)
);

CREATE UNIQUE INDEX uq_employee_permissions_active
    ON employee_permissions (employee_id, permission_id) WHERE status = 'ACTIVE';
CREATE INDEX ix_employee_permissions_employee_id ON employee_permissions (employee_id);
CREATE INDEX ix_employee_permissions_permission_id ON employee_permissions (permission_id);

-- ---------------------------------------------------------------------------------------------
-- Access policies and Separation of Duties rules
-- ---------------------------------------------------------------------------------------------

CREATE TABLE access_policies (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    policy_type   VARCHAR(16)  NOT NULL,
    job_title     VARCHAR(100),
    department_id UUID         REFERENCES departments (id),
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_access_policies_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_access_policies_type CHECK (
        (policy_type = 'JOB_TITLE' AND job_title IS NOT NULL AND department_id IS NULL)
        OR (policy_type = 'DEPARTMENT' AND department_id IS NOT NULL AND job_title IS NULL)),
    CONSTRAINT uq_access_policies_name UNIQUE (name)
);

-- One active policy per job title and per department, so a rule always has a single policy to apply.
CREATE UNIQUE INDEX uq_access_policies_active_job_title
    ON access_policies (LOWER(job_title)) WHERE policy_type = 'JOB_TITLE' AND status = 'ACTIVE';
CREATE UNIQUE INDEX uq_access_policies_active_department
    ON access_policies (department_id) WHERE policy_type = 'DEPARTMENT' AND status = 'ACTIVE';

CREATE TABLE policy_permissions (
    policy_id     UUID NOT NULL REFERENCES access_policies (id),
    permission_id UUID NOT NULL REFERENCES permissions (id),
    PRIMARY KEY (policy_id, permission_id)
);

CREATE TABLE sod_rules (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    severity    VARCHAR(16)  NOT NULL,
    status      VARCHAR(16)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_sod_rules_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_sod_rules_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT uq_sod_rules_name UNIQUE (name)
);

CREATE TABLE sod_rule_permissions (
    sod_rule_id   UUID NOT NULL REFERENCES sod_rules (id),
    permission_id UUID NOT NULL REFERENCES permissions (id),
    PRIMARY KEY (sod_rule_id, permission_id)
);

-- ---------------------------------------------------------------------------------------------
-- Audit runs and violations
-- ---------------------------------------------------------------------------------------------

CREATE TABLE audit_runs (
    id                                 UUID          PRIMARY KEY,
    status                             VARCHAR(16)   NOT NULL,
    trigger_type                       VARCHAR(16)   NOT NULL,
    started_by                         UUID          REFERENCES users (id),
    started_at                         TIMESTAMPTZ   NOT NULL,
    completed_at                       TIMESTAMPTZ,
    total_employees                    INTEGER       NOT NULL DEFAULT 0,
    total_violations                   INTEGER       NOT NULL DEFAULT 0,
    employees_without_job_title_policy INTEGER       NOT NULL DEFAULT 0,
    employees_without_department_policy INTEGER      NOT NULL DEFAULT 0,
    error_message                      VARCHAR(1000),
    CONSTRAINT ck_audit_runs_status CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED')),
    CONSTRAINT ck_audit_runs_trigger CHECK (trigger_type IN ('MANUAL', 'SCHEDULED'))
);

-- Only one audit can be RUNNING at a time; the database rejects a concurrent second run.
CREATE UNIQUE INDEX uq_audit_runs_single_running ON audit_runs ((TRUE)) WHERE status = 'RUNNING';
CREATE INDEX ix_audit_runs_started_at ON audit_runs (started_at DESC);

CREATE TABLE violations (
    id                  UUID          PRIMARY KEY,
    employee_id         UUID          NOT NULL REFERENCES employees (id),
    audit_run_id        UUID          NOT NULL REFERENCES audit_runs (id),
    last_audit_run_id   UUID          NOT NULL REFERENCES audit_runs (id),
    rule_id             VARCHAR(100)  NOT NULL,
    violation_type      VARCHAR(50)   NOT NULL,
    severity            VARCHAR(16)   NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    violation_fingerprint VARCHAR(64) NOT NULL,
    detected_at         TIMESTAMPTZ   NOT NULL,
    last_detected_at    TIMESTAMPTZ   NOT NULL,
    condition_cleared_at TIMESTAMPTZ,
    status              VARCHAR(16)   NOT NULL,
    resolved_at         TIMESTAMPTZ,
    resolved_by         UUID          REFERENCES users (id),
    version             BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_violations_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_violations_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'FALSE_POSITIVE')),
    CONSTRAINT ck_violations_resolution CHECK (
        (status IN ('RESOLVED', 'FALSE_POSITIVE')) = (resolved_at IS NOT NULL AND resolved_by IS NOT NULL))
);

-- A fingerprint identifies one underlying issue. Only one record per issue may be "live":
-- OPEN or IN_PROGRESS, or FALSE_POSITIVE while its condition has not cleared (suppression).
CREATE UNIQUE INDEX uq_violations_live_fingerprint ON violations (violation_fingerprint)
    WHERE status IN ('OPEN', 'IN_PROGRESS')
       OR (status = 'FALSE_POSITIVE' AND condition_cleared_at IS NULL);
CREATE INDEX ix_violations_employee_id ON violations (employee_id);
CREATE INDEX ix_violations_status ON violations (status);
CREATE INDEX ix_violations_severity ON violations (severity);
CREATE INDEX ix_violations_detected_at ON violations (detected_at DESC);
CREATE INDEX ix_violations_audit_run_id ON violations (audit_run_id);

CREATE TABLE violation_comments (
    id           UUID          PRIMARY KEY,
    violation_id UUID          NOT NULL REFERENCES violations (id),
    author_id    UUID          NOT NULL REFERENCES users (id),
    text         VARCHAR(2000) NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL
);

CREATE INDEX ix_violation_comments_violation_id ON violation_comments (violation_id, created_at);

CREATE TABLE violation_status_history (
    id           UUID          PRIMARY KEY,
    violation_id UUID          NOT NULL REFERENCES violations (id),
    old_status   VARCHAR(16),
    new_status   VARCHAR(16)   NOT NULL,
    changed_by   UUID          REFERENCES users (id),
    changed_at   TIMESTAMPTZ   NOT NULL
);

CREATE INDEX ix_violation_status_history_violation_id ON violation_status_history (violation_id, changed_at);

-- ---------------------------------------------------------------------------------------------
-- Audit log of actions performed in the application
-- ---------------------------------------------------------------------------------------------

CREATE TABLE audit_logs (
    id          UUID         PRIMARY KEY,
    actor_id    UUID         REFERENCES users (id),
    action      VARCHAR(50)  NOT NULL,
    target_type VARCHAR(50)  NOT NULL,
    target_id   UUID,
    old_value   JSONB,
    new_value   JSONB,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX ix_audit_logs_target ON audit_logs (target_type, target_id);
CREATE INDEX ix_audit_logs_actor_id ON audit_logs (actor_id);

-- The audit log is append-only: the database itself rejects updates and deletes.
CREATE FUNCTION reject_audit_log_modification() RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_logs_append_only
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW EXECUTE FUNCTION reject_audit_log_modification();
