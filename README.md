# Employee Access Control Auditor

Backend for auditing employee roles and permissions: excessive privileges, inactive accounts,
expired access and Separation of Duties conflicts.

Stack: Java 21, Spring Boot 3.5, PostgreSQL 17, Flyway, Maven Wrapper.

## Requirements

- JDK 21
- Docker (PostgreSQL for local runs, Testcontainers for integration tests)

## Run locally

1. Create `.env` from `.env.example` and set `DB_PASSWORD`.
2. Start PostgreSQL:
   ```
   docker compose up -d postgres
   ```
3. Start the application with the same password in the environment:
   ```
   cd backend
   DB_PASSWORD=<password> ./mvnw spring-boot:run
   ```

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/access_auditor` | JDBC URL |
| `DB_USERNAME` | `access_auditor` | Database user |
| `DB_PASSWORD` | none, required | Database password |

## Tests

Run from `backend/`:

- Unit tests: `./mvnw test`
- Unit and integration tests (Docker must be running): `./mvnw verify`

## Documentation

- [Requirements analysis and implementation plan](docs/analysis.md)
