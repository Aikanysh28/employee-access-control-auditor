# Employee Access Control Auditor

Backend for managing and auditing employee access rights: business roles, direct permissions,
temporary access, job title and department policies, Separation of Duties rules and an
append-only audit log.

Stack: Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, PostgreSQL 17, Flyway,
MapStruct, Maven Wrapper, JUnit 5, Mockito, Testcontainers.

## Status

| Phase | State |
|---|---|
| 1. Project setup, database schema | done |
| 2. Users, employees, departments, roles, permissions, assignments, policies, SoD rules | done |
| 3. JWT authentication and role-based authorization | done |
| 4. Audit engine and violation management | done |
| 5. Reports, CSV export, scheduled audits | planned |
| 6. Swagger, Docker image, CI | planned |
| 7. Frontend | planned |

## Requirements

- JDK 21
- Docker (PostgreSQL for local runs, Testcontainers for integration tests)

## Run locally

1. Create `.env` from `.env.example` and set `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 32`)
   and `BOOTSTRAP_ADMIN_PASSWORD`.
2. Start PostgreSQL:
   ```
   docker compose up -d postgres
   ```
3. Start the application with the same variables in the environment:
   ```
   cd backend
   ./mvnw spring-boot:run
   ```
4. Log in as the bootstrap administrator:
   ```
   curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"admin@company.com","password":"<BOOTSTRAP_ADMIN_PASSWORD>"}'
   ```
   Send the returned token as `Authorization: Bearer <token>`.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/access_auditor` | JDBC URL |
| `DB_USERNAME` | `access_auditor` | Database user |
| `DB_PASSWORD` | none, required | Database password |
| `JWT_SECRET` | none, required | Base64 HMAC key, at least 256 bits |
| `JWT_ACCESS_TOKEN_TTL` | `PT1H` | Access token lifetime |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | empty | Create the first ADMIN when none exists |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` in the `local` profile | Allowed frontend origins |
| `AUDIT_BATCH_SIZE` | `200` | Employees evaluated per transaction during an audit |
| `AUDIT_INACTIVE_ACCOUNT_ENABLED` | `true` | Turns the inactive account rule on or off |
| `AUDIT_INACTIVE_DAYS` | `90` | Days without a corporate login after which an account is inactive |

## API overview

All endpoints are under `/api/v1` and, except login, require a bearer token.

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/login`, `GET /auth/me`, `POST /auth/change-password` |
| Users | `GET/POST /users`, `GET /users/{id}`, `PATCH /users/{id}/status`, `PUT /users/{id}/system-roles` |
| Employees | `GET/POST /employees`, `GET/PUT /employees/{id}`, `PATCH /employees/{id}/status`, `PATCH /employees/{id}/last-login`, `POST /employees/{id}/user`, `GET /employees/{id}/audit-logs` |
| Access | `POST /employees/{id}/roles`, `DELETE /employees/{id}/roles/{roleId}`, `POST /employees/{id}/permissions`, `DELETE /employees/{id}/permissions/{permissionId}`, `GET /employees/{id}/assignments`, `GET /employees/{id}/effective-permissions` |
| Departments | `GET/POST /departments`, `GET/PUT /departments/{id}`, `PATCH /departments/{id}/status`, `GET /departments/{id}/employees` |
| Roles | `GET/POST /roles`, `GET/PUT /roles/{id}`, `PATCH /roles/{id}/status`, `POST/DELETE /roles/{id}/permissions/{permissionId}`, `GET /roles/{id}/employees` |
| Permissions | `GET/POST /permissions`, `GET/PUT /permissions/{id}`, `PATCH /permissions/{id}/status` |
| Policies | `GET/POST /access-policies`, `GET/PUT /access-policies/{id}`, `PATCH /access-policies/{id}/status` |
| SoD rules | `GET/POST /sod-rules`, `GET/PUT /sod-rules/{id}`, `PATCH /sod-rules/{id}/status` |
| Audits | `POST /audits` (202, runs in the background), `GET /audits`, `GET /audits/{id}` |
| Violations | `GET /violations` (filters: `severity`, `status`, `violationType`, `employeeId`, `auditRunId`, `from`, `to`), `GET /violations/{id}`, `PATCH /violations/{id}/status`, `GET/POST /violations/{id}/comments`, `GET /violations/{id}/history` |
| Audit log | `GET /audit-logs` |

Errors use RFC 7807 problem details. The role required for each endpoint is listed in
[docs/business-rules.md](docs/business-rules.md#authorization-matrix-section-3).

## Tests

Run from `backend/`:

- Unit tests: `./mvnw test`
- Unit and integration tests (Docker must be running): `./mvnw verify`

## Documentation

- [Requirements analysis and implementation plan](docs/analysis.md)
- [Business rules and implementation decisions](docs/business-rules.md)
