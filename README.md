# Spring Boot Backend Boilerplate

A reusable, domain-agnostic backend foundation for Spring Boot applications. It ships with JWT authentication, rotating refresh tokens, device sessions, user management, role-based access control with granular permissions, auditing and a consistent API contract, so a new project can start directly on its business features.

## Contents

- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Quick start with Docker](#quick-start-with-docker)
- [Running locally](#running-locally)
- [Configuration](#configuration)
- [Database](#database)
- [Authentication](#authentication)
- [Roles and permissions](#roles-and-permissions)
- [Security](#security)
- [Auditing](#auditing)
- [API reference](#api-reference)
- [Example requests](#example-requests)
- [Extending the boilerplate](#extending-the-boilerplate)
- [Production checklist](#production-checklist)

## Architecture

The code is organized by module under `com.example.boilerplate`. Each feature module is split into layers: `controller`, `service`, `repository`, `entity`, `dto` and `mapper`.

```mermaid
flowchart TB
    Client[API client] --> Chain

    subgraph Security[security]
        Chain[Filter chain: CORS, headers, rate limit]
        JWT[JWT validation and authentication converter]
    end

    Chain --> JWT
    Chain --> Controllers
    JWT --> Controllers

    subgraph API[REST controllers]
        Controllers[auth / users / roles / permissions / audit-logs]
    end

    subgraph Services[Application services]
        Auth[authentication]
        User[user]
        Role[role]
        Perm[permission]
        Authz[authorization]
        Audit[audit]
        Notif[notification]
    end

    Controllers --> Auth
    Controllers --> User
    Controllers --> Role
    Controllers --> Perm
    Controllers --> Audit

    JWT --> Authz
    JWT -. SessionValidator .-> Auth
    Auth --> User
    Auth --> Notif
    Auth --> Audit
    User -. UserAccountLifecycle .-> Auth
    User --> Role
    User --> Authz
    User --> Audit
    Role --> Perm
    Role --> Authz
    Role --> Audit

    subgraph Infra[infrastructure]
        Mail[SMTP email sender]
        Limiter[In-memory rate limiter]
    end

    Notif -. NotificationService .-> Mail
    Chain -. RateLimiter .-> Limiter

    Services --> DB[(PostgreSQL)]
    Mail --> SMTP[SMTP server]
```

Dashed arrows are interfaces implemented by another module. They keep compile-time dependencies acyclic and mark the main extension points.

| Package | Responsibility |
| --- | --- |
| `config` | Typed configuration properties, JPA auditing, OpenAPI, startup bootstrap |
| `common` | Response envelope, base entities, pagination and filtering helpers, validation |
| `security` | Filter chain, JWT issuing and validation, principal, error handlers, rate limit filter |
| `authentication` | Login, sessions, refresh tokens, activation, verification, password flows, initial setup |
| `authorization` | Resolution of effective authorities and privilege-escalation checks |
| `user`, `role`, `permission` | Administration of users, roles and the permission catalog |
| `audit` | Security audit trail |
| `exception` | Application exceptions and global error handling |
| `notification` | Notification contract and after-commit asynchronous dispatch |
| `infrastructure` | SMTP and in-memory rate limiter implementations |

## Technology stack

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.2 (Web MVC, Validation, Data JPA, Mail, Actuator) |
| Security | Spring Security 7 with OAuth2 Resource Server (Nimbus JOSE) |
| Database | PostgreSQL 18, Flyway |
| Mapping and code generation | MapStruct, Lombok |
| API docs | springdoc-openapi 3 (Swagger UI) |
| Build and runtime | Maven, Docker, Docker Compose |
| Testing | JUnit Jupiter and Mockito (via `spring-boot-starter-test`) |

Spring Boot 4 manages JUnit 6. It keeps the `org.junit.jupiter` API of JUnit 5, and the managed version is used to stay compatible with Spring Framework 7. The test dependencies and `test` profile are configured; no test sources are included.

## Prerequisites

- Docker with Docker Compose v2.24 or later, **or**
- JDK 21, Maven 3.9+, a PostgreSQL server and an SMTP server for running outside Docker.

## Quick start with Docker

```bash
docker compose up -d
```

This starts three services, all bound to `127.0.0.1`:

| Service | Address | Purpose |
| --- | --- | --- |
| `app` | http://localhost:8080 | The API, running with the `dev` profile |
| `postgres` | localhost:5432 | Database, persisted in the `postgres-data` volume |
| `mailpit` | http://localhost:8025 | Captures outgoing email |

Swagger UI is at http://localhost:8080/swagger-ui.html.

### Create the first administrator

There is no default password. Choose one of these options.

**One-time setup (default in dev).** On first start the application logs a single-use token:

```bash
docker compose logs app | grep "setup token"

curl -X POST http://localhost:8080/api/v1/setup \
  -H 'Content-Type: application/json' \
  -d '{"setupToken":"<token>","name":"Admin","email":"admin@example.com","password":"Change-Me-Now-123!"}'
```

**Environment variables.** Copy `.env.example` to `.env`, set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`, and start the stack. The account is created once. Remove the password from the environment afterwards.

Setup happens only once per database. After that, `POST /api/v1/setup` returns `409`.

### Useful commands

```bash
docker compose ps                 # health status
docker compose logs -f app        # application logs
docker compose up -d --build      # rebuild after code changes
docker compose down               # stop, keeping data
docker compose down -v            # stop and delete the database volume
```

## Running locally

Start only the dependencies, then run the application with Maven:

```bash
docker compose up -d postgres mailpit
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
```

To build an executable jar: `mvn clean package` produces `target/app.jar`.

## Configuration

| File | Purpose |
| --- | --- |
| `application.yml` | Shared, production-safe defaults. Required values have no fallback |
| `application-dev.yml` | Local defaults, ephemeral JWT key, Swagger UI, Mailpit |
| `application-test.yml` | Separate test database, cheap hashing, rate limiting off |
| `application-prod.yml` | Requires explicit configuration, JSON logs, setup endpoint off |

Select a profile with `SPRING_PROFILES_ACTIVE`. Startup fails if a required variable is missing. Durations accept values such as `30s`, `15m`, `24h` and `7d`.

### Environment variables

| Variable | Default | Description |
| --- | --- | --- |
| `APP_NAME` | `backend-boilerplate` | Application name |
| `SERVER_PORT` | `8080` | HTTP port (`APP_PORT` for the Compose host port) |
| `FORWARD_HEADERS_STRATEGY` | `none` (`native` in prod) | Handling of `X-Forwarded-*` headers |
| `DB_URL` | built from host, port, name | JDBC URL. Required in prod |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5432`, `app` | Used when `DB_URL` is unset |
| `DB_USERNAME`, `DB_PASSWORD` | required (dev fallback only) | Database credentials |
| `DB_POOL_SIZE` | `10` (`20` in prod) | Connection pool size |
| `TEST_DB_URL`, `TEST_DB_NAME` | `app_test` | Database for the test profile |
| `JWT_SECRET` | none | Base64 HMAC key of at least 32 bytes (HS256) |
| `JWT_PRIVATE_KEY`, `JWT_PUBLIC_KEY` | none | PEM RSA keys, PKCS#8 and X.509 (RS256) |
| `JWT_ISSUER`, `JWT_AUDIENCE` | derived from `APP_NAME` | Required in prod |
| `JWT_ACCESS_TOKEN_TTL` | `15m` | Access token lifetime |
| `JWT_CLOCK_SKEW` | `30s` | Allowed clock skew |
| `REFRESH_TOKEN_TTL` | `7d` | Lifetime of each refresh token |
| `SESSION_MAX_LIFETIME` | `30d` | Absolute session lifetime |
| `MAX_SESSIONS_PER_USER` | `10` | Oldest sessions are revoked beyond this |
| `ACTIVATION_TOKEN_TTL` | `48h` | Activation link lifetime |
| `EMAIL_VERIFICATION_TOKEN_TTL` | `24h` | Verification link lifetime |
| `PASSWORD_RESET_TOKEN_TTL` | `30m` | Reset link lifetime |
| `AUTH_EMAIL_COOLDOWN` | `1m` | Minimum interval between repeated emails |
| `REQUIRE_VERIFIED_EMAIL` | `true` | Block login until the email is verified |
| `TOKEN_CLEANUP_CRON` | `0 30 3 * * *` | Schedule for purging stale tokens |
| `BCRYPT_STRENGTH` | `12` | BCrypt cost |
| `LOCKOUT_MAX_ATTEMPTS` | `5` | Failed attempts before lockout |
| `LOCKOUT_DURATION` | `15m` | Automatic lock duration; `0` means until unlocked |
| `RATE_LIMIT_ENABLED` | `true` | Toggle rate limiting |
| `RATE_LIMIT_CAPACITY`, `RATE_LIMIT_PERIOD` | `10` per `1m` | Requests per IP and endpoint |
| `RATE_LIMIT_MAX_CLIENTS` | `100000` | Upper bound on tracked clients |
| `CORS_ALLOWED_ORIGINS` | empty | Comma-separated origins. Required in prod |
| `CORS_ALLOWED_METHODS`, `CORS_ALLOWED_HEADERS`, `CORS_EXPOSED_HEADERS`, `CORS_ALLOW_CREDENTIALS`, `CORS_MAX_AGE` | see `application.yml` | CORS tuning |
| `SMTP_HOST`, `SMTP_PORT` | required, `587` | SMTP server |
| `SMTP_USERNAME`, `SMTP_PASSWORD` | empty | SMTP credentials |
| `SMTP_AUTH`, `SMTP_STARTTLS` | `true` | SMTP security |
| `MAIL_FROM` | `no-reply@example.com` | Sender address. Required in prod |
| `FRONTEND_URL` | `http://localhost:3000` | Base for emailed links. Required in prod |
| `ACTIVATION_URL`, `VERIFICATION_URL`, `PASSWORD_RESET_URL` | derived from `FRONTEND_URL` | Link templates containing `{token}` |
| `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | unset | Initial administrator |
| `BOOTSTRAP_SETUP_ENABLED` | `true` (`false` in prod) | One-time setup endpoint |
| `ADMIN_DEFAULT_PERMISSIONS`, `USER_DEFAULT_PERMISSIONS` | see `application.yml` | Initial permissions per role |
| `DEFAULT_USER_ROLE` | `USER` | Role given to new users |
| `API_DOCS_ENABLED` | `false` (`true` in dev) | OpenAPI and Swagger UI |

### Generating signing keys

```bash
# HS256
openssl rand -base64 48

# RS256
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out private.pem
openssl rsa -in private.pem -pubout -out public.pem
```

PEM values may use literal `\n` in place of line breaks. Configure either an HMAC secret or an RSA pair.

## Database

Flyway applies the migrations in `src/main/resources/db/migration` at startup, and Hibernate validates the schema against the entities (`ddl-auto: validate`).

| Migration | Content |
| --- | --- |
| `V1__create_rbac_schema.sql` | Users, roles, permissions and join tables |
| `V2__create_auth_schema.sql` | Sessions, refresh tokens, action tokens, bootstrap state |
| `V3__create_audit_schema.sql` | Audit log |
| `V4__seed_default_rbac.sql` | Core permissions and system roles |

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : "assigned in"
    roles ||--o{ role_permissions : grants
    permissions ||--o{ role_permissions : "granted in"
    users ||--o{ user_sessions : opens
    user_sessions ||--o{ refresh_tokens : rotates
    users ||--o{ action_tokens : receives
```

Entities use UUID primary keys. Users are soft-deleted, and a partial unique index lets the email of a deleted user be reused. Never edit a migration that has been applied; add a new version instead.

## Authentication

### Login flow

```mermaid
sequenceDiagram
    participant C as Client
    participant A as API
    participant D as Database
    C->>A: POST /auth/login (email, password)
    A->>D: Load and lock user
    A->>A: Verify BCrypt hash
    alt Wrong password
        A->>D: Increment failures, lock if limit reached, audit
        A-->>C: 401 INVALID_CREDENTIALS
    else Account disabled, locked or unverified
        A-->>C: 403 with reason
    else Success
        A->>D: Record last login, create session, store refresh token hash
        A-->>C: 200 access token + refresh token
    end
    C->>A: Request with Authorization: Bearer <access token>
    A->>A: Verify signature, issuer, audience, expiry
    A->>D: Check session and account, load permissions
    A-->>C: Response
```

Account status is disclosed only after a correct password. Unknown accounts take the same hashing path as known ones.

The access token carries `iss`, `aud`, `sub`, `sid`, `jti`, `iat`, `nbf` and `exp`. Permissions are read from the database on each request, so logout, account changes and permission changes apply immediately.

### Refresh flow

```mermaid
sequenceDiagram
    participant C as Client
    participant A as API
    participant D as Database
    C->>A: POST /auth/refresh (refresh token)
    A->>D: Find token by SHA-256 hash, lock owner
    alt Token valid and unused
        A->>D: Mark token used, store new token hash
        A-->>C: 200 new access token + new refresh token
    else Token already used
        A->>D: Revoke the whole session, audit reuse
        A-->>C: 401 INVALID_REFRESH_TOKEN
    else Unknown, expired or revoked
        A-->>C: 401 INVALID_REFRESH_TOKEN
    end
```

Each refresh token works once. Clients should serialize refresh calls, because two parallel refreshes with the same token are treated as reuse and end the session.

### Account lifecycle

- **Activation.** Creating a user without a password emails an activation link. The user calls `POST /auth/activate` to set a password, which also verifies the email.
- **Verification.** Creating a user with a password, or changing a user's email, emails a verification link for `POST /auth/verify-email`.
- **Password reset.** `POST /auth/forgot-password` always returns `202`. Resetting the password revokes all sessions and clears temporary lockouts.
- **Password change.** Requires the current password and revokes every other session.
- **Sessions.** Each login records the device name, user agent and IP address. Users can list and revoke their sessions.

Passwords must have at least 12 characters, at most 72 bytes, and include uppercase, lowercase, a digit and a special character.

## Roles and permissions

Users hold any number of roles, and roles hold any number of permissions. A user's authorities are the union of the permissions of their enabled roles.

| Role | Initial access |
| --- | --- |
| `SUPER_ADMIN` | Every permission in the catalog, including those added later. Cannot be modified |
| `ADMIN` | All core permissions (configurable) |
| `USER` | `REPORT_READ` (configurable) |

Configured defaults are applied once, on the first start. Later changes made through the API are preserved across restarts.

Endpoints declare the permission they need:

```java
@PreAuthorize("hasAuthority('USER_READ')")
```

Roles are also exposed as authorities with the `ROLE:` prefix, for example `hasAuthority('ROLE:ADMIN')`. The prefix avoids collisions with permission codes such as `ROLE_READ`. Prefer checking permissions.

Safeguards:

- Callers other than super administrators can only grant permissions they hold, and can only manage users and roles whose permissions are a subset of their own. Anyone who creates users therefore needs the permissions of the default role.
- Choosing or changing a user's roles requires `USER_ASSIGN_ROLES`.
- Users cannot disable, lock or delete themselves, and the last active super administrator is protected.
- System roles cannot be deleted or renamed by code. A role assigned to users cannot be deleted.

## Security

- Stateless bearer authentication. CSRF protection is disabled because no cookies are used. If you move tokens into cookies, enable CSRF protection.
- All endpoints require authentication except those in `app.security.public-endpoints`.
- Refresh, activation, verification, reset and setup tokens are 256-bit random values stored only as SHA-256 hashes.
- Rate limiting per client IP and endpoint returns `429` with `Retry-After`.
- Security headers: CSP, `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`, no-store caching and HSTS over HTTPS.
- Request DTOs whitelist writable fields and unknown JSON properties are rejected.
- DTOs holding secrets redact them in `toString()`, and error responses omit internal details.

## Auditing

Entities extending `AuditableEntity` get `created_at`, `updated_at`, `created_by` and `updated_by` from Spring Data JPA auditing. The auditor is the acting user's ID, or `system`.

The `audit_logs` table records logins, failures, lockouts, logouts, token reuse, password events, and changes to users, roles and permissions. Query it with `GET /api/v1/audit-logs`.

## API reference

All paths are under `/api/v1`. The interactive specification is at `/swagger-ui.html` and `/v3/api-docs`.

### Authentication

| Method | Path | Access |
| --- | --- | --- |
| POST | `/setup` | One-time setup token |
| POST | `/auth/login` | Public |
| POST | `/auth/refresh` | Public |
| POST | `/auth/forgot-password` | Public |
| POST | `/auth/reset-password` | Public |
| POST | `/auth/activate` | Public |
| POST | `/auth/verify-email` | Public |
| POST | `/auth/resend-verification` | Public |
| POST | `/auth/logout` | Authenticated |
| POST | `/auth/logout-all` | Authenticated |
| POST | `/auth/change-password` | Authenticated |
| GET | `/auth/me` | Authenticated |
| GET | `/auth/sessions` | Authenticated |
| DELETE | `/auth/sessions/{id}` | Authenticated |

### Administration

| Method | Path | Permission |
| --- | --- | --- |
| POST | `/users` | `USER_CREATE` |
| GET | `/users`, `/users/{id}` | `USER_READ` |
| PUT | `/users/{id}` | `USER_UPDATE` |
| PATCH | `/users/{id}/status` | `USER_UPDATE` |
| DELETE | `/users/{id}` | `USER_DELETE` |
| POST | `/roles` | `ROLE_CREATE` |
| GET | `/roles`, `/roles/{id}`, `/roles/{id}/permissions` | `ROLE_READ` |
| PUT | `/roles/{id}`, `/roles/{id}/permissions` | `ROLE_UPDATE` |
| DELETE | `/roles/{id}` | `ROLE_DELETE` |
| GET | `/permissions`, `/permissions/{id}`, `/permissions/modules` | `PERMISSION_READ` |
| GET | `/audit-logs` | `AUDIT_READ` |

List endpoints accept `page` (zero-based), `size` (max 100) and `sort=property,asc|desc`.

| Endpoint | Filters |
| --- | --- |
| `/users` | `search` (name or email), `enabled`, `locked`, `emailVerified`, `role` |
| `/roles` | `search`, `enabled` |
| `/permissions` | `search`, `module` |
| `/audit-logs` | `eventType`, `outcome`, `actorId`, `targetType`, `targetId`, `from`, `to` |

Health probes are public at `/actuator/health`, `/actuator/health/liveness` and `/actuator/health/readiness`.

### Response format

```json
{ "success": true, "message": "Operation completed successfully", "data": {}, "timestamp": "2026-12-29T10:00:00Z" }
```

```json
{
  "success": false,
  "message": "Validation failed",
  "errors": [{ "code": "INVALID_FIELD", "field": "email", "message": "must be a well-formed email address" }],
  "timestamp": "2026-12-29T10:00:00Z"
}
```

Paged `data` contains `content`, `page`, `size`, `totalElements`, `totalPages`, `first` and `last`.

## Example requests

```bash
API=http://localhost:8080/api/v1

# Log in
TOKEN=$(curl -s -X POST $API/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"Change-Me-Now-123!","deviceName":"laptop"}' \
  | jq -r .data.accessToken)
AUTH="Authorization: Bearer $TOKEN"

# Current profile
curl $API/auth/me -H "$AUTH"

# Invite a user (activation email)
curl -X POST $API/users -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"name":"Jane Doe","email":"jane@example.com"}'

# Search users
curl "$API/users?search=jane&enabled=true&page=0&size=10&sort=name,asc" -H "$AUTH"

# Disable a user
curl -X PATCH $API/users/<id>/status -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"enabled":false}'

# Create a role and assign permissions
curl -X POST $API/roles -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"name":"Support","code":"SUPPORT","description":"Support staff"}'
curl -X PUT $API/roles/<id>/permissions -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"permissionIds":["<permission-id>"]}'

# Refresh and log out
curl -X POST $API/auth/refresh -H 'Content-Type: application/json' -d '{"refreshToken":"<token>"}'
curl -X POST $API/auth/logout -H "$AUTH"
```

## Extending the boilerplate

### 1. Rename the project

- Update `groupId`, `artifactId` and `name` in `pom.xml`.
- Move `com/example/boilerplate` to your package and replace the package name in sources and in `application-dev.yml`.
- Set `APP_NAME`.

### 2. Add permissions

Create `V5__add_order_permissions.sql`:

```sql
INSERT INTO permissions (code, name, description, module) VALUES
    ('ORDER_READ',   'Read orders',   'View orders',   'ORDER'),
    ('ORDER_CREATE', 'Create orders', 'Create orders', 'ORDER');

-- Grant to an existing role in databases that are already initialized.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ADMIN' AND p.module = 'ORDER';
```

`SUPER_ADMIN` receives new permissions automatically. For fresh installations you can also list them under `app.bootstrap.default-role-permissions`. Remove the sample `REPORT_*` permissions the same way if you do not need them, and drop them from the defaults.

To add a seeded role, insert it with `defaults_applied = FALSE` and add an entry for it in `default-role-permissions`.

### 3. Add a feature module

Create `order/` with `controller`, `service`, `repository`, `entity`, `dto` and `mapper`, using the `role` module as a template.

- Extend `AuditableEntity` and add a matching migration.
- Annotate mappers with `@Mapper(config = CentralMapperConfig.class)`.
- Use `Specifications` and `PageRequests.sanitize` for filtering and safe sorting.
- Throw subclasses of `ApplicationException` for expected errors.
- Inject `CurrentUserProvider` to read the caller and `AuditService` to record events.
- Wrap results in `ApiResponse` and guard each endpoint:

```java
@PreAuthorize("hasAuthority('ORDER_READ')")
@GetMapping
public ApiResponse<PageResponse<OrderResponse>> search(Pageable pageable) {
    return ApiResponse.success(orderService.search(pageable));
}
```

New endpoints require authentication by default. Add public ones to `app.security.public-endpoints` and sensitive ones to `app.security.rate-limit.paths`.

### 4. Replace implementations

| Interface | Typical replacement |
| --- | --- |
| `RateLimiter` | Redis-backed limiter shared across instances |
| `NotificationService` | Transactional email provider, SMS or a message queue |
| `AuthorityResolver` | Cached authority lookup |
| `AuditService` | Forwarding to a SIEM or event stream |
| `AccessTokenIssuer` | Additional claims or an external signer |

### 5. Add tests

Put tests under `src/test/java` and activate the `test` profile with `@ActiveProfiles("test")`.

## Production checklist

- Set `SPRING_PROFILES_ACTIVE=prod` and provide every required variable from a secret manager.
- Provision the administrator through environment variables, then remove the password.
- Terminate TLS in front of the service. With `FORWARD_HEADERS_STRATEGY=native`, make sure only your proxy can reach the application.
- Restrict `CORS_ALLOWED_ORIGINS` to known origins.
- Replace the in-memory rate limiter when running more than one instance.
- Use a least-privilege database user and keep `API_DOCS_ENABLED=false` unless needed.
- The bundled `docker-compose.yml` is intended for local development.
