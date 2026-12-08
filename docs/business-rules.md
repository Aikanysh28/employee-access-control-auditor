# Business rules and their implementation

This document records how the requirements of the specification are implemented where the
specification leaves the technical details open. Sections refer to the specification.

## Users and employees (sections 2, 4)

- An application user and an employee are separate records. `employees.user_id` is nullable and
  unique, which gives the optional one-to-one link.
- Authentication is rejected when the user is `INACTIVE` or when the linked employee is `INACTIVE`.
- The same check runs on every authenticated request against the database, so a previously issued
  JWT stops working as soon as the user or the linked employee is deactivated.
- Application login never changes `employees.last_login_at`. That field describes the employee's
  corporate systems and is changed only through `PATCH /employees/{id}/last-login`.

## Authorization matrix (section 3)

System roles are loaded from the database on every request, so a role change applies to tokens
that were already issued.

| Area | ADMIN | AUDITOR | VIEWER |
|---|---|---|---|
| Application users (`/users`) | manage | none | none |
| Employees: list, details, assignments, effective permissions | read | read | read |
| Employees: create, update, status, last login, link user | write | none | none |
| Employee audit history, audit log (`/audit-logs`) | read | read | none |
| Departments, permissions, business roles, policies, SoD rules | read, write | read | none |
| Assign and revoke access | write | none | none |
| Start an audit (`POST /audits`) | yes | yes | no |
| Audit run history, violations, their comments and status history | read | read | read |
| Change violation status, comment on violations | yes | yes | no |

## Access assignments (section 4, module 7)

- Assignment statuses: `ACTIVE`, `REVOKED`, `EXPIRED`. Rows are never deleted.
- An assignment is effective when its status is `ACTIVE`, it is not revoked, `expires_at` is empty
  or in the future, and its role or permission is `ACTIVE`. For a role assignment, each permission
  of the role must also be `ACTIVE`.
- Only one `ACTIVE` assignment of the same role or permission per employee is allowed. A partial
  unique index enforces this even under concurrent requests.
- Access can only be assigned to an `ACTIVE` employee, and only an `ACTIVE` role or permission can
  be assigned (422 otherwise).
- If an employee still has an assignment that is marked `ACTIVE` but whose expiry date has passed,
  a new assignment of the same role or permission first moves the old one to `EXPIRED`. This keeps
  the old record in history and does not count as a duplicate active assignment.

## Effective permissions (section 5)

- `EffectivePermissionsService` is the only place that calculates effective permissions. It runs
  one SQL query that unions role-based and direct assignments for one or many employees.
- A permission granted by several sources appears once, with every source listed in `sources`
  (role sources first, then the direct one).
- A permission's `name` cannot change after creation, because policies, SoD rules and violation
  fingerprints refer to it.

## Access policies (section 6)

- `access_policies.policy_type` is `JOB_TITLE` or `DEPARTMENT`. Allowed permissions are stored in
  `policy_permissions`.
- Job titles are matched case-insensitively and without surrounding spaces.
- At most one `ACTIVE` policy may exist per job title and per department.
- An employee without an applicable active policy is reported as `NO_POLICY_CONFIGURED` for that
  policy type. This is not a violation. The audit run stores how many employees had no policy of
  each type, and the missing-policy report is calculated from the current data.

## Violations (section 8)

- `violation_fingerprint` is the SHA-256 of: rule id, employee id, the offending permission or
  sorted permission combination, and the policy or SoD rule id where relevant. It contains no
  timestamps.
- A repeated detection of an `OPEN` or `IN_PROGRESS` violation updates `last_detected_at` and
  `last_audit_run_id` of that record.
- A `RESOLVED` violation is never reopened; a repeated detection creates a new record.
- A `FALSE_POSITIVE` violation suppresses repeated detection while its condition persists. When a
  completed audit no longer detects the condition, `condition_cleared_at` is set. If the condition
  appears again later, a new record is created.
- A partial unique index allows only one "live" record per fingerprint (`OPEN`, `IN_PROGRESS`, or
  `FALSE_POSITIVE` with a condition that has not cleared).
- Status transitions by users: `OPEN` and `IN_PROGRESS` can change to each other and to `RESOLVED`
  or `FALSE_POSITIVE`. `RESOLVED` and `FALSE_POSITIVE` are final (422 on any further change);
  they record `resolved_at` and `resolved_by`. A status change may carry a comment.
- Every status change is written to `violation_status_history`; the creation by the audit engine
  is the first entry, with an empty `changed_by`. Resolving writes the audit log action
  `VIOLATION_RESOLVED`, other changes `VIOLATION_STATUS_CHANGED`, comments `VIOLATION_COMMENTED`.
- Severity and description are fixed when a violation is created. A repeated detection only
  updates `last_detected_at`, `last_audit_run_id` and clears `condition_cleared_at`, with a bulk
  update that never conflicts with a user changing the status at the same time.
- `condition_cleared_at` is also set on `OPEN` and `IN_PROGRESS` violations that a completed audit
  no longer detects. They stay open until a user decides, and the field tells the reviewer that the
  cause seems to be gone. A false positive marked after the audit started is not cleared by it.

### Rules and severities

| Rule id | Type | Severity | Finds |
|---|---|---|---|
| `EXCESSIVE_PRIVILEGES` | `EXCESSIVE_PRIVILEGES` | HIGH | each effective permission not allowed by the job title policy |
| `UNAUTHORIZED_DEPARTMENT_ACCESS` | `UNAUTHORIZED_DEPARTMENT_ACCESS` | HIGH | each effective permission not allowed by the department policy |
| `SOD:<rule id>` | `SOD_CONFLICT` | from the SoD rule | an employee holding every permission of an active SoD rule |
| `EXPIRED_ACCESS` | `EXPIRED_ACCESS` | MEDIUM | each assignment past `expires_at` but still `ACTIVE` (the audit does not change it) |
| `INACTIVE_ACCOUNT` | `INACTIVE_ACCOUNT` | MEDIUM | an `ACTIVE` employee whose last corporate login is older than `audit.inactive-account.inactive-days` (90) |
| `INACTIVE_ACCOUNT_NEVER_LOGGED_IN` | `INACTIVE_ACCOUNT` | MEDIUM | an `ACTIVE` employee who never logged in and was hired more than that many days ago |

- Permission rules check employees of every status: a deactivated employee who still holds access
  is a finding. The inactivity rule checks only `ACTIVE` employees, so deactivated employees are
  not reported again.
- Without an applicable policy the policy rules report nothing for that employee; the run counts
  `NO_POLICY_CONFIGURED` instead, for `ACTIVE` employees only.
- `audit.inactive-account.enabled: false` turns the inactivity rule off.
- The privilege escalation rule (advanced) is not part of this phase.

## Audit execution (section 10)

- A partial unique index on `audit_runs` allows only one `RUNNING` audit. A second start request
  returns 409 Conflict. This works across application instances because it is enforced by the
  database.
- `POST /audits` registers a `RUNNING` run and answers 202 with `{auditId, status, startedAt}`. The
  audit runs in the background after that transaction commits; `GET /audits/{id}` shows the result.
- Concurrent access changes: the audit evaluates batches of employees (`audit.batch-size`, 200) in
  id order, each batch in its own transaction, with the audit start time as the reference time for
  expiry and inactivity checks. Policies and SoD rules are read once at the start. Changes made
  while an audit is running are picked up by the next audit. Detection and recording of one batch
  is atomic.
- A failed audit is marked `FAILED` with a short error message; details are only in the
  application log. Batches recorded before the failure stay recorded, and conditions are not
  marked as cleared, because only a completed audit has seen every employee.
- On startup, runs still `RUNNING` (the application stopped during an audit) are marked `FAILED`.
  This assumes one application instance.
- `total_violations` of a run counts new and repeated detections, without suppressed false
  positives.

## Audit log (section 9)

- Every change made through the API writes an audit log record in the same transaction.
- `audit_logs` is append-only: a database trigger rejects `UPDATE` and `DELETE`.
- Old and new values are stored as JSON snapshots of response DTOs, which never contain password
  hashes or tokens.
