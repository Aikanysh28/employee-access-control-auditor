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

## Audit execution (section 10)

- A partial unique index on `audit_runs` allows only one `RUNNING` audit. A second start request
  returns 409 Conflict. This works across application instances because it is enforced by the
  database.
- Concurrent access changes: the audit evaluates each page of employees in its own read
  transaction, with the audit start time as the reference time for expiry checks. Changes made
  while an audit is running are picked up by the next audit. Violation detection and recording
  for one employee is atomic.

## Audit log (section 9)

- Every change made through the API writes an audit log record in the same transaction.
- `audit_logs` is append-only: a database trigger rejects `UPDATE` and `DELETE`.
- Old and new values are stored as JSON snapshots of response DTOs, which never contain password
  hashes or tokens.
