# Employee Access Control Auditor — анализ ТЗ и план реализации

Дата: 2026-12-08. Статус: согласовано, ТЗ обновлено с ответами на вопросы (раздел 8).

## 1. Исходное состояние

- Директория `C:\Users\user\Documents\myproject` пуста, git-репозиторий не инициализирован. Существующего кода и соглашений нет.
- Окружение: JDK 21 (Temurin 21.0.13), Docker 29, git 2.56. Maven не установлен, поэтому сборка пойдёт через Maven Wrapper (`mvnw`).

## 2. Требования

### 2.1. Функциональные (MVP)

| Модуль | Суть |
|---|---|
| Auth | Логин по email/паролю, BCrypt, JWT access token, смена пароля, bootstrap первого ADMIN |
| Системные роли | ADMIN / AUDITOR / VIEWER, проверка на backend для каждого endpoint |
| Employees | CRUD без физического удаления, смена статуса, поиск/фильтры/пагинация, назначения и история сотрудника |
| Departments | CRUD, деактивация, сотрудники отдела |
| Business roles | CRUD, привязка/отвязка permissions, сотрудники роли |
| Permissions | Атомарные права (name, resource, action) |
| Access assignments | Роль или прямое право сотруднику, временный доступ (expiresAt), отзыв с сохранением истории |
| Audit engine | Правила: Excessive Privileges, Inactive Accounts, Expired Access, SoD |
| Violations | Хранение, фильтры, смена статуса, комментарии, история, без дублей активных нарушений |
| Audit log | Неизменяемый журнал действий пользователей (old/new value), в одной транзакции с изменением |
| Audit runs | Ручной запуск через API, история, защита от параллельного запуска |
| Reports | Summary, отчёты по нарушениям/доступам/неактивным/SoD, фильтры, CSV |
| Инфраструктура | Flyway, Docker Compose, Swagger, unit + integration (Testcontainers) |

### 2.2. Advanced (после MVP)

Scheduled audit (02:00), Unauthorized Department Access, Privilege Escalation, Telegram, GitHub Actions, расширенная аналитика, Redis (только при обосновании).

### 2.3. Нефункциональные

Безопасность (JWT, BCrypt, без stack trace и секретов в ответах и логах), производительность (пагинация, индексы, без N+1, один запрос на эффективные права), надёжность (транзакции, откат, отсутствие дублей), поддерживаемость (модульный монолит, тесты).

## 3. Сущности и связи

```
users ──< user_system_roles >── system_roles
users ──(0..1)── employees              (см. вопрос 1)
departments ──< employees
business_roles ──< role_permissions >── permissions
employees ──< employee_roles >── business_roles        (assignment: assignedAt, expiresAt, revokedAt, status, assignedBy, reason)
employees ──< employee_permissions >── permissions     (то же)
access_policies ──< access_policy_permissions >── permissions   (политика должности, см. вопрос 2)
departments ──< department_policies >── permissions
sod_rules ──< sod_rule_permissions >── permissions
audit_runs ──< violations >── employees
violations ──< violation_comments
violations ──< violation_status_history
audit_logs (actor → users, target_type + target_id без FK)
```

Таблиц-связок `access_policy_permissions`, `sod_rule_permissions`, `violation_status_history` нет в списке ТЗ, но без них не нормализовать «набор прав политики/SoD-правила» и «историю нарушения». Это техническое решение, бизнес-смысл не меняется.

## 4. Ключевая бизнес-логика

**Эффективные права сотрудника** = права из активных ролевых назначений + активные прямые назначения. Активное назначение: `status = ACTIVE`, `revoked_at IS NULL`, `expires_at IS NULL OR expires_at > now()`. Один SQL-запрос `UNION` по двум путям, с указанием источника (ROLE с именем роли / DIRECT). Индексы на `employee_roles(employee_id)`, `employee_permissions(employee_id)`, `role_permissions(role_id)`.

**Запрет дублей активных назначений** — частичный уникальный индекс `UNIQUE (employee_id, role_id) WHERE status = 'ACTIVE'` плюс проверка в сервисе (409). Индекс защищает от гонки.

**Дедупликация нарушений** — у каждого нарушения есть `fingerprint` (тип + сотрудник + предмет: id права, id SoD-правила, id назначения). Частичный уникальный индекс `UNIQUE (fingerprint) WHERE status IN ('OPEN','IN_PROGRESS')`. Повторный аудит находит существующее активное нарушение и не создаёт новое. После RESOLVED повторное обнаружение создаёт новую запись.

**Audit run**: `POST /audits` создаёт запись RUNNING и возвращает 202 Accepted; правила выполняются асинхронно. Защита от параллельного запуска — частичный уникальный индекс `UNIQUE (status) WHERE status = 'RUNNING'` (работает и при нескольких экземплярах), при конфликте 409. Сотрудники обрабатываются страницами; каждое правило получает `AuditContext` с заранее загруженными данными (политики, SoD-правила, эффективные права страницы сотрудников), чтобы не было N+1. Согласованность: время аудита фиксируется в `startedAt`, «активность» назначений считается относительно него; изменения доступа во время аудита попадут в следующий запуск. Это будет записано в docs/business-rules.md.

**Audit log** пишется в той же транзакции, что и изменение (`AuditLogService.record(...)` вызывается из сервиса). Обновление и удаление записей журнала в API отсутствуют. Пароли и токены в old/new value не попадают (DTO-снимки без секретов).

## 5. Архитектура

Модульный монолит по пакетам из ТЗ (`com.company.accessauditor.{employee, department, role, permission, access, audit, violation, auditlog, report, security, common, config}`). Внутри модуля: controller → service → repository, entity, dto, mapper (MapStruct). Модули обращаются друг к другу только через сервисы, не через чужие репозитории. Audit engine — Strategy: `AuditRule` с реализациями на каждое правило; `AuditEngine` собирает все бины `AuditRule` через DI, включение правил через `application.yml`.

Ошибки: свои исключения (`ResourceNotFoundException` → 404, `ConflictException` → 409, `BusinessRuleException` → 422), `@RestControllerAdvice` с ответом в формате RFC 7807 `ProblemDetail`.

Зависимости: spring-boot-starter-web, data-jpa, security, validation, oauth2-resource-server (JWT через Nimbus, без сторонних JWT-библиотек), flyway, postgresql, mapstruct, springdoc-openapi, test, testcontainers. Lombok не используется: DTO — Java records, у сущностей обычные геттеры.

## 6. API (дополнения к таблице ТЗ)

В таблице раздела 9 не хватает endpoint-ов для функций из разделов 3–5. Добавляю их по тем же правилам REST:

- `POST /auth/change-password`
- `GET/POST /users`, `PATCH /users/{id}/status` — управление пользователями системы (ADMIN), иначе AUDITOR и VIEWER не создать (см. вопрос 1)
- `PUT /departments/{id}`, `PATCH /departments/{id}/status`, `GET /departments/{id}/employees`
- `GET/PUT /roles/{id}`, `DELETE /roles/{id}/permissions/{permissionId}`, `GET /roles/{id}/employees`, `PATCH /roles/{id}/status`
- `POST /permissions`, `PUT /permissions/{id}`
- `GET /employees/{id}/assignments` (история), `GET /employees/{id}/effective-permissions`, `DELETE /employees/{id}/permissions/{permissionId}`, `GET /employees/{id}/audit-logs`
- `GET/POST/PUT /access-policies`, `/department-policies`, `/sod-rules`
- `GET /audits/{id}`
- `POST /violations/{id}/comments`, `GET /violations/{id}/history`
- `GET /reports/employee-access`, `/reports/inactive-accounts`, `/reports/sod`

Права: чтение — все три роли (журнал аудита и политики — ADMIN и AUDITOR), изменение справочников и назначений — ADMIN, запуск аудита и смена статуса нарушения — ADMIN и AUDITOR.

## 7. План реализации (фазы ТЗ, каждая — отдельные коммиты)

1. **Setup**: Maven wrapper, Spring Boot 3.5.x, профили `local`/`test`, Docker Compose с PostgreSQL, Flyway V1, пакеты, `common` (ошибки, пагинация), Testcontainers-тест загрузки контекста.
2. **Core**: departments → permissions → business roles → employees → access assignments (+ запрос эффективных прав), audit log сразу, т.к. ТЗ требует запись в той же транзакции.
3. **Security**: users/system roles, bootstrap ADMIN из переменных окружения, JWT, `@PreAuthorize`/правила в `SecurityFilterChain`, смена пароля, тесты 401/403.
4. **Audit engine**: AuditRun, AuditContext, 4 MVP-правила, violations (статусы, комментарии, история, дедупликация).
5. **Reports**: summary, отчёты, CSV; scheduled audit.
6. **Finish**: Swagger, Dockerfile приложения, GitHub Actions, README и docs/.

Frontend (React + TypeScript + Vite) — фаза 7, после backend.

## 8. Ответы на вопросы

Вопросы закрыты обновлённой версией ТЗ (2026-12-08):

1. `users` и `employees` разделены, связь необязательная один-к-одному через `employees.user_id`. Вход запрещён, если пользователь или связанный сотрудник INACTIVE; статус проверяется по БД на каждом защищённом запросе. Логин в приложение не меняет `lastLoginAt`.
2. Политики двух типов в одной таблице `access_policies` (`JOB_TITLE`, `DEPARTMENT`) со связкой `policy_permissions`. Нет политики — статус `NO_POLICY_CONFIGURED`, не нарушение.
3. Права сотрудников не авторизуют доступ к API; проверяется исключение просроченных и отозванных назначений из эффективных прав.
4. FALSE_POSITIVE подавляет повторное обнаружение, пока причина не исчезнет; после исчезновения и повторного появления создаётся новая запись.
5. Frontend: React + TypeScript + Vite, фаза 7, после backend.
6. Публичный репозиторий в аккаунте GitHub Aikanysh28.

Технические решения по этим правилам описаны в [business-rules.md](business-rules.md).

## 9. Принятые допущения (не меняют бизнес-смысл, можно оспорить)

- Inactive Accounts проверяет только ACTIVE сотрудников. Сотрудник без `lastLoginAt` считается нарушением, если `hiredAt` старше порога; описание нарушения отличается («never logged in»).
- Правила по правам (Excessive, Expired, SoD, Department) проверяют всех сотрудников, включая INACTIVE: оставшийся доступ у уволенного сотрудника тоже риск.
- Severity по умолчанию: SoD — из правила; Excessive Privileges — HIGH; Unauthorized Department Access — HIGH; Expired Access — MEDIUM; Inactive Account — MEDIUM.
- Expired Access: аудит только фиксирует нарушение, статус назначения автоматически не меняется. Для расчёта прав просроченное назначение уже не действует.
- Отдел с ACTIVE сотрудниками деактивировать нельзя (409).
- Физическое удаление через API не реализуется: ТЗ требует сохранять историю.
- Telegram, Redis, распределённые блокировки — не в MVP.
