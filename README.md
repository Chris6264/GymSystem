# Gym System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Build](https://img.shields.io/badge/Build-Maven-C71A36)
![API](https://img.shields.io/badge/REST-19%20operations-blue)
![Actuator](https://img.shields.io/badge/Monitoring-Actuator-6DB33F)
![Prometheus](https://img.shields.io/badge/Metrics-Prometheus-E6522C)
![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D)
![Security](https://img.shields.io/badge/Security-Spring%20Security-6DB33F)
![JWT](https://img.shields.io/badge/Auth-JWT%20Bearer-blue)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-97.42%25-brightgreen)
![Branch Coverage](https://img.shields.io/badge/Branch%20Coverage-92.11%25-brightgreen)

A Gym CRM REST API developed as part of the **EPAM Java Specialization Program — Spring Boot and Spring Security modules**. It manages trainer and trainee profiles, training sessions and trainer assignments using Spring Boot, Spring MVC, embedded Apache Tomcat, PostgreSQL and Hibernate ORM.

The Spring Boot migration builds on the REST v3.0.0 implementation. It replaces manual server bootstrap and persistence configuration with Spring Boot auto-configuration, introduces Actuator, custom health indicators and Prometheus metrics, and supports local, development, staging, production and isolated testing environments.

The Spring Security module replaces HTTP Basic authentication with stateless JWT Bearer authentication. It adds credential-based login and self-reactivation, persistent brute-force protection, access token versioning, per-token logout with database-backed revocation, scheduled cleanup and a configurable CORS policy.

The project follows hexagonal architecture and exposes 19 REST operations, preserving role and ownership checks, validation, standardized errors and transaction-correlated logging. The latest Spring Security JaCoCo report (December 24, 2026) records 97.42% line coverage and 92.11% branch coverage. Historical results are retained below; verify the integrated revision before publication.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Spring profiles](#spring-profiles)
- [Database model](#database-model)
- [Authentication and business rules](#authentication-and-business-rules)
- [Spring Security](#spring-security)
- [REST API](#rest-api)
- [CORS](#cors)
- [OpenAPI and Swagger UI](#openapi-and-swagger-ui)
- [Actuator and monitoring](#actuator-and-monitoring)
- [Testing and code coverage](#testing-and-code-coverage)
- [Logging](#logging)
- [Troubleshooting](#troubleshooting)

## Features

- Public trainer and trainee registration with generated unique credentials and a JWT access token.
- Stateless JWT Bearer authentication, signed access tokens and database-backed active profile, role and token version validation.
- BCrypt password hashing, credential-based login and secure password changes.
- Persistent brute-force protection: three failed attempts trigger a five-minute account lock.
- Secure self-reactivation through a dedicated credentials-based operation; inactive users cannot use regular protected endpoints.
- Per-user token versioning invalidates previously issued access tokens after password and active status changes.
- Logout revokes only the current access token using its unique token ID; scheduled cleanup removes expired revocations.
- Centralized CORS with explicitly allowed origins, methods and headers, successful preflight processing and no cookie-based credentials.
- Profile retrieval, updates, activation and deactivation; trainee hard deletion with cascading cleanup.
- Trainer assignment replacement and discovery of active unassigned trainers.
- Training creation and owner-scoped searches with optional filters.
- Read-only training type catalog.
- Jakarta Bean Validation, centralized ProblemDetail responses and HTTP status codes.
- Request/response summaries, transaction identifiers and credential redaction.
- Automatically generated OpenAPI specification and interactive Swagger UI.
- Spring Boot startup and embedded Tomcat lifecycle management.
- Profile-specific database configuration for local, dev, stg, prod and test.
- Actuator health, info, metrics and Prometheus endpoints on a dedicated loopback management port.
- Custom health indicators for the training catalog, database schema and HikariCP connection pool.
- Transaction-aware registration counters, a training creation timer and PostgreSQL-backed gauges.
- Unit, MockMvc and PostgreSQL integration tests with JaCoCo coverage.

## Architecture

The project follows **Hexagonal Architecture (Ports and Adapters)**. Domain models are independent of JPA, and persistence adapters translate between domain objects and database entities. The following diagram shows logical component relationships rather than literal servlet filter ordering.

```mermaid
flowchart TD
    Client[HTTP client / Swagger UI] --> Tomcat[Embedded Tomcat]
    Tomcat --> Filter[Request logging filter / MDC]
    Filter --> Security[Spring Security filter chains]
    Security --> CORS[CORS policy for API]
    CORS --> JWT[JWT decoder and authentication converter]
    JWT --> Revocation[Token revocation and account state checks]
    Revocation --> Authorization[Security authorization]
    CORS -. public request without token .-> Authorization
    Authorization --> MVC[Spring MVC DispatcherServlet]
    MVC --> Controllers[REST controllers]
    MVC --> Errors[Global exception handler]
    Revocation -. uses persistence .-> DAO
    Controllers --> Facade[GymFacade]
    Controllers --> WebMapper[Web DTO mappers]
    Main[Main / SpringBootApplication] --> Boot[Spring Boot auto-configuration]
    Profiles[Spring profiles and environment variables] --> Boot
    Boot -. configures .-> Tomcat
    Boot -. configures .-> JPA
    Boot -. configures .-> Pool
    Facade --> In[Input ports / Use cases]
    In --> Services[Application services]
    Services --> Domain[Domain models and validation]
    Services --> Auth[Authentication and credential services]
    Auth --> Out[Output ports]
    Out --> AuthMgr[Spring Security authentication managers]
    AuthMgr --> Attempts[Persistent login attempt checks]
    Attempts --> DB
    Out --> Issuer[JWT token issuer]
    Cleanup[Scheduled revocation cleanup] --> Services
    Services --> Out
    Out --> DAO[JPA DAO adapters]
    DAO --> Mapper[Entity / domain mappers]
    DAO --> JPA[EntityManager / Hibernate]
    Out --> BCrypt[BCrypt adapter]
    Out --> Metrics[Micrometer metric adapters]
    JPA --> Pool[HikariCP / JDBC]
    Pool --> DB[(PostgreSQL)]
    Seed[Boot SQL catalog initialization] --> DB
    Gauges[Database gauges / JdbcTemplate] --> DB
    Health[Custom health indicators] --> DB
    Health --> Pool
    Metrics --> Registry[MeterRegistry]
    Gauges --> Registry
    Registry --> Actuator[Actuator on port 8081]
    Health --> Actuator
    Actuator --> Prometheus[Prometheus scrape endpoint]
```

| Layer | Responsibility |
|---|---|
| Domain | Business models, validation and credential generation rules |
| Application | Use cases, DTOs, authentication, authorization, orchestration and output ports |
| Infrastructure | REST controllers, DTOs, Spring Security authentication and JWT adapters, CORS, logging, OpenAPI, JPA entities, DAO adapters, mappers, converters, BCrypt, scheduling, monitoring adapters and Spring configuration |

Design principles include dependency inversion, dependency injection, Facade, DAO, separation of concerns, SOLID, KISS and DRY. Prefer constructor injection with final references for mandatory service dependencies in new or refactored components; setter injection remains appropriate for optional configuration or where an earlier training exercise explicitly requires it. The final refactoring migrated `TrainingService`, `TrainerService`, `TraineeService`, `TrainingTypeService` and `UserCredentialsService` from setter injection to constructor injection with final dependency references, without changing their business contracts. Hibernate dirty checking manages changes to managed entities; JPQL handles fixed queries and the JPA Criteria API builds dynamic training searches.

## Technology stack

| Technology | Purpose |
|---|---|
| Java 21 | Language and runtime |
| Spring Boot 4.2.1 | Application startup, starters and auto-configuration |
| Spring Framework | IoC, DI, MVC, ORM, JDBC and transactions |
| Embedded Apache Tomcat | Spring Boot-managed HTTP server |
| Jakarta Bean Validation | Request validation |
| Jackson | JSON serialization and deserialization |
| MapStruct / Lombok | Compile-time mapping and boilerplate reduction |
| Springdoc OpenAPI / Swagger UI | Generated API contract and interactive documentation |
| Hibernate ORM / Jakarta Persistence | Object-relational mapping |
| PostgreSQL 17 / PostgreSQL JDBC | Relational database and database driver |
| HikariCP | Connection pooling |
| Spring Profiles and Config Data | External environment configuration |
| Spring Boot Actuator | Health and management endpoints |
| Micrometer / Prometheus registry | Custom metrics and scrape output |
| Spring Security / BCrypt | Stateless filter chains, credentials-based authentication, password hashing and access control |
| Spring Security OAuth2 Resource Server / JWT | HS256 token issuance and Bearer token validation |
| SLF4J / Logback | Application logging |
| Maven | Dependency management and build |
| JUnit Jupiter / Mockito / MockMvc | Unit and integration tests |
| JaCoCo | Coverage analysis |
| Docker Compose (optional) | Local database infrastructure |

The Spring Boot parent manages supported dependency versions. The project's `pom.xml` remains authoritative for explicit overrides and resolved versions. The migration was tested using Java 21 and PostgreSQL 17.

## Project structure

```text
gym-system/
├── .env                     # Local development configuration (not tracked)
├── .env.test                # Local test configuration (not tracked)
├── .env.example             # Recommended sanitized template
├── .env.test.example        # Recommended sanitized test template
├── docker-compose.yml       # Docker Compose configuration
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/epam/training/
    │   │   ├── Main.java
    │   │   ├── application/
    │   │   │   ├── dto/
    │   │   │   ├── exception/
    │   │   │   ├── facade/
    │   │   │   ├── port/in/
    │   │   │   ├── port/out/
    │   │   │   ├── security/
    │   │   │   └── service/
    │   │   ├── domain/
    │   │   │   ├── model/
    │   │   │   └── service/
    │   │   └── infrastructure/
    │   │       ├── config/
    │   │       ├── persistence/
    │   │       │   ├── converter/
    │   │       │   ├── dao/jpa/
    │   │       │   ├── entity/
    │   │       │   └── mapper/
    │   │       ├── security/
    │   │       ├── scheduling/
    │   │       ├── monitoring/
    │   │       │   ├── health/
    │   │       │   └── metrics/
    │   │       └── web/
    │   │           ├── advice/
    │   │           ├── controller/
    │   │           ├── dto/request/
    │   │           ├── dto/response/
    │   │           ├── exception/
    │   │           ├── filter/
    │   │           ├── mapper/
    │   │           └── security/
    │   └── resources/
    │       ├── db/schema/001-create-revoked-tokens.sql
    │       ├── db/seed/training_types.sql
    │       ├── application.properties
    │       ├── application-local.properties
    │       ├── application-dev.properties
    │       ├── application-stg.properties
    │       ├── application-prod.properties
    │       ├── application-test.properties
    │       ├── swagger-ui/
    │       └── logback.xml
    └── test/
        ├── java/com/epam/training/
        │   ├── application/
        │   ├── domain/
        │   ├── infrastructure/
        │   └── support/
        └── resources/
            └── junit-platform.properties
```

## Getting started

### Prerequisites

- JDK 21 and Apache Maven
- PostgreSQL 17 (native installation or Docker with Compose v2)
- PostgreSQL command-line tools (`psql`, `pg_dump`) for provisioning
- Git

```bash
java -version
mvn -version
psql --version
```

### 1. Clone the repository

```bash
git clone https://github.com/Chris6264/GymSystem.git
cd GymSystem
git switch main
```

Use the published Spring Security release tag when a specific version is required.

### 2. Configure the environment

Copy the sanitized templates in the project root:

```bash
cp .env.example .env
cp .env.test.example .env.test
```

Replace the example usernames, passwords and JWT signing secrets with your actual local configuration. The recommended example roles are `gym_app` and `gym_test`; create them first or use the corresponding existing local roles. Never commit actual credentials.

Generate a separate Base64-encoded signing secret for each environment (at least 32 random bytes before encoding):

```bash
openssl rand -base64 32
```

Copy the generated value directly into the relevant untracked environment file; the placeholder below is not a working secret. Do not share it or reuse it across environments.

Local and development `.env` (one shared file):

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=gym_system
DB_USER=gym_app
DB_PASSWORD=your_local_password
DB_POOL_NAME=GymSystemLocalPool
DB_POOL_MAX_SIZE=10
DB_POOL_MIN_IDLE=2
DB_CONNECTION_TIMEOUT=30000
DB_IDLE_TIMEOUT=600000
DB_MAX_LIFETIME=1800000
HIBERNATE_DDL_AUTO=update
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=true
HIBERNATE_JDBC_TIME_ZONE=UTC
DB_INIT_MODE=always
SERVER_PORT=8080
MANAGEMENT_PORT=8081
JWT_ISSUER=gym-system
JWT_AUDIENCE=gym-system-api
JWT_SECRET=your_generated_base64_secret
JWT_ACCESS_TOKEN_TTL=15m
JWT_REVOCATION_CLEANUP_ENABLED=true
JWT_REVOCATION_CLEANUP_INTERVAL=600000
JWT_REVOCATION_RETENTION_BUFFER=PT1M
CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:5173
```

Test `.env.test`:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_USER=gym_test
DB_PASSWORD=your_test_password
JWT_ISSUER=gym-system
JWT_AUDIENCE=gym-system-api
JWT_SECRET=your_generated_test_base64_secret
JWT_ACCESS_TOKEN_TTL=15m
```

Spring Boot imports the same `.env` file for both `local` (optional import) and `dev` (required import). The `test` profile imports the required `.env.test` file instead. Staging and production receive configuration through their deployment environment rather than importing the local file.

**Database selection:** `DB_NAME` overrides the fallback database name for both local and dev. For example, setting `DB_NAME=gym_system_dev` in `.env` makes even the local profile connect to `gym_system_dev`. These databases have independent users, passwords, account locks and token revocations. The test profile fixes the database name to `gym_system_test` and uses separate test credentials.

OS environment variables may override values imported from the files. Confirm the effective target before starting the app or executing tests. The Hibernate schema is fixed to `public`, consistent with native SQL, health checks and integration tests.

| Setting | Purpose |
|---|---|
| `SERVER_PORT` | REST server port (default 8080) |
| `MANAGEMENT_PORT` | Loopback management server port (default 8081) |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL connection target |
| `DB_USER`, `DB_PASSWORD` | Database credentials |
| `DB_POOL_*` | Local and deployment HikariCP pool settings |
| `HIBERNATE_DDL_AUTO`, `HIBERNATE_SHOW_SQL` | Local schema management and SQL output |
| `DB_INIT_MODE` | Local catalog initialization (`always` or `never`) |
| `JWT_SECRET` | Required Base64 signing secret, decoded length at least 32 bytes |
| `JWT_ISSUER`, `JWT_AUDIENCE` | Expected issuer and audience of access tokens |
| `JWT_ACCESS_TOKEN_TTL` | Access token lifetime; default `15m` |
| `JWT_REVOCATION_CLEANUP_ENABLED` | Scheduled cleanup switch; default true, disabled in test |
| `JWT_REVOCATION_CLEANUP_INTERVAL` | Fixed delay in milliseconds; default 600000 |
| `JWT_REVOCATION_RETENTION_BUFFER` | Extra retention after expiration; default `PT1M` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated exact web origins; no wildcard |

Add or retain the following in `.gitignore`:

```gitignore
.env
.env.*
!.env.example
!.env.*.example
```

Verify that the real files are ignored and not tracked:

```bash
git check-ignore .env .env.test
git ls-files -- .env .env.test
```

The second command must return no paths. Track sanitized templates only.

### 3. Prepare PostgreSQL

Use your native PostgreSQL installation, or start the repository's optional Compose database infrastructure:

```bash
docker compose up -d
docker compose ps
```

The Java application runs on the host by default. Do not start a second database on the same port if PostgreSQL is already running locally.

Using an administrative role (substitute the actual role), connect to PostgreSQL:

```bash
psql -h localhost -U admin -d postgres
```

If needed, create the two local roles and assign passwords interactively:

```sql
CREATE ROLE gym_app LOGIN;
CREATE ROLE gym_test LOGIN;
```

```text
\password gym_app
\password gym_test
```

Create the databases only if they do not already exist:

```sql
CREATE DATABASE gym_system OWNER gym_app;
CREATE DATABASE gym_system_dev OWNER gym_app;
CREATE DATABASE gym_system_stg OWNER gym_app;
CREATE DATABASE gym_system_prod OWNER gym_app;
CREATE DATABASE gym_system_test OWNER gym_test;
```

The dev, stg and prod databases above are local simulations, not deployed infrastructure. In an actual deployment, use environment-specific, least-privilege roles and credentials. Restrict database grants as needed; a database name alone does not provide access isolation.

**Warning:** tests use Hibernate `create-drop` and truncate tables. Use a dedicated, disposable test database and credentials with no access to valuable data. The integration test guard checks the actual database name before per-test truncation. Hibernate schema initialization runs before that guard, so dedicated test credentials and an isolated disposable database are essential.

### 4. Build and start local development

```bash
mvn clean verify
mvn spring-boot:run
```

The default profile is `local`. You can also start `com.epam.training.Main` from your IDE with the project root as its working directory.

Spring Boot auto-configures the embedded Tomcat server, data source and JPA infrastructure. Stop the application with Ctrl+C or the IDE stop control; Spring Boot manages shutdown.

To build and run the executable JAR:

```bash
mvn clean package
java -jar target/gym-system-1.0-SNAPSHOT.jar --spring.profiles.active=local
```

If the Maven artifact version changes, use the actual generated JAR name. Verify the API at `http://localhost:8080/swagger-ui/index.html` and health at `http://localhost:8081/actuator/health`.

### 5. Stop PostgreSQL (when using Compose)

```bash
docker compose stop
# Or remove containers and networks while retaining named volumes:
docker compose down
```

Do not use `docker compose down -v` unless intentionally deleting the database volume and all its data.

## Spring profiles

Spring Boot loads common settings from `application.properties` and environment-specific overrides from `application-{profile}.properties`. All six application property files, including `application-test.properties`, live under `src/main/resources`.

| Profile | Default database | Config source | Hibernate DDL | SQL seed | Default max pool | Health details | Revocation cleanup |
|---|---|---|---|---|---:|---|---|
| local (default) | gym_system | .env (optional) | update | always | 10 | always | enabled |
| dev | gym_system_dev | .env (required) | update | always | 10 | always | enabled |
| stg | gym_system_stg | Deployment environment | validate | never | 15 | never | enabled |
| prod | gym_system_prod | Deployment environment | validate | never | 20 | never | enabled |
| test | gym_system_test (fixed name) | .env.test (required) | create-drop | always | 5 | always | disabled |

The local DDL and seed settings can be overridden by supported `.env` keys. Dev fixes DDL to update and seed initialization to always. Pool sizes are defaults, not production capacity recommendations. Staging and production must receive independent database credentials, signing secrets and explicitly configured frontend origins. The cleanup switch may be overridden outside test.

The default database names are fallback values, not guarantees of the effective target. In particular, a shared `.env` containing `DB_NAME=gym_system_dev` selects that database in both local and dev. Set the intended database explicitly when switching environments, stop the old process and restart the application. Check the database in pgAdmin or psql:

```sql
SELECT current_database(), current_schema();
```

If a table or user exists in one database but not another, first check which database the running application uses. Never switch a development or test process to a production database.

### Select a profile

```bash
# Reads the shared .env; local is also the default
mvn spring-boot:run -Dspring-boot.run.profiles=local

# Force the target database for a local session when needed
DB_NAME=gym_system mvn spring-boot:run -Dspring-boot.run.profiles=local

# Reads the same .env, with an explicit development target
DB_NAME=gym_system_dev mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Run one command at a time; stop the previous instance before starting another on the same ports. Local and dev use their shared environment file for credentials and secrets unless overridden.

For staging or production, provide deployment-specific environment variables. The commands below are for local simulations only; use a secret manager or an equivalent secure deployment mechanism for actual environments:

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_USER=gym_app
printf "Database password: "
read -rs DB_PASSWORD
export DB_PASSWORD
printf "\nJWT signing secret (Base64): "
read -rs JWT_SECRET
export JWT_SECRET
printf "\n"
```

Use the appropriate separate role and signing secret for each simulated environment. The default CORS policy for staging and production allows no cross-origin frontend unless `CORS_ALLOWED_ORIGINS` is provided.

### Prepare staging and production schemas

The staging and production profiles validate an existing schema rather than modifying it. For local verification, first let dev create its schema, then export only definitions (no user data). Run the following against the empty staging and production simulation databases:

```bash
pg_dump -h localhost -U gym_app --schema-only --no-owner --no-privileges \
  -d gym_system_dev -f /tmp/gym-system-schema.sql

psql -X -h localhost -U gym_app -d gym_system_stg \
  -v ON_ERROR_STOP=1 --single-transaction \
  -f /tmp/gym-system-schema.sql -f src/main/resources/db/seed/training_types.sql

psql -X -h localhost -U gym_app -d gym_system_prod \
  -v ON_ERROR_STOP=1 --single-transaction \
  -f /tmp/gym-system-schema.sql -f src/main/resources/db/seed/training_types.sql
```

Do not restore over populated databases. Real deployments should use versioned, reviewed schema migrations and secure credentials; automated versioned migrations are not part of this module.

For an existing JWT-enabled database, the repository supplies `src/main/resources/db/schema/001-create-revoked-tokens.sql` for the new revocation table and expiration index. It is not a complete schema or an automatically executed migration. Review and apply required schema changes (including `users.token_version`, `login_attempts` and catalog data if missing) before starting staging or production. Back up existing databases and never copy development users or tokens into production.

Start the profiles individually:

```bash
DB_NAME=gym_system_stg CORS_ALLOWED_ORIGINS=https://stg-frontend.example.com \
  mvn spring-boot:run -Dspring-boot.run.profiles=stg

# Use production-specific credentials, JWT secret and actual frontend origin.
DB_NAME=gym_system_prod CORS_ALLOWED_ORIGINS=https://frontend.example.com \
  mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

Check the selected profile, actual database JDBC URL and HikariCP pool name in startup logs, then query:

```bash
curl -fsS http://localhost:8081/actuator/health
```

Use a fresh terminal or clear previously exported connection variables before returning to local development so they do not override `.env`. The test profile is activated automatically by the integration test base class using `@ActiveProfiles("test")`.

## Database model

Eight relational tables represent users, role-specific profiles, training sessions, the training type catalog, trainer assignments, persistent login attempts and revoked JWT IDs. The schema below focuses on the domain and security-relevant fields.

```mermaid
erDiagram
    USERS ||--o| TRAINERS : has
    USERS ||--o| TRAINEES : has
    USERS ||--o| LOGIN_ATTEMPTS : tracks
    TRAINING_TYPES ||--o{ TRAINERS : specialization
    TRAINING_TYPES ||--o{ TRAININGS : classifies
    TRAINERS ||--o{ TRAININGS : conducts
    TRAINEES ||--o{ TRAININGS : attends
    TRAINERS ||--o{ TRAINEE_TRAINERS : assigned
    TRAINEES ||--o{ TRAINEE_TRAINERS : assigned
    USERS {
        bigint user_id PK
        varchar first_name
        varchar last_name
        varchar user_name UK
        varchar password
        boolean active
        bigint token_version
    }
    LOGIN_ATTEMPTS {
        bigint user_id PK
        int failed_attempts
        timestamptz locked_until
    }
    REVOKED_TOKENS {
        varchar token_id PK
        timestamptz expires_at
    }
    TRAINERS {
        bigint trainer_id PK
        bigint user_id FK,UK
        bigint specialization_id FK
    }
    TRAINEES {
        bigint trainee_id PK
        bigint user_id FK,UK
        date date_of_birth
        varchar address
    }
    TRAININGS {
        bigint training_id PK
        bigint trainee_id FK
        bigint trainer_id FK
        bigint training_type_id FK
        varchar training_name
        date training_date
        bigint training_duration
    }
    TRAINING_TYPES {
        bigint training_type_id PK
        varchar training_type_name UK
    }
    TRAINEE_TRAINERS {
        bigint trainee_id PK,FK
        bigint trainer_id PK,FK
    }
```

- Usernames are unique across both profile types.
- Each role-specific profile has its own generated primary key and a one-to-one user relationship.
- Trainees own the bidirectional many-to-many trainer relationship; the join table has a composite key.
- A training references one trainer, one trainee and one training type.
- Dates use `LocalDate` / SQL `DATE`; training durations use Java `Duration` and are persisted as whole seconds (`BIGINT`).
- Deleting a trainee hard-deletes the associated user and relevant trainings, while preserving trainer profiles and unrelated records.
- Removing an assignment does not remove historical trainings or trainer profiles.
- `users.token_version` starts at zero and changes when passwords or active status change.
- `login_attempts` persists account-specific login failure counts and lock expiration.
- `revoked_tokens` stores the unique JWT ID (`jti`, varchar 255) and its expiration as a timestamp with time zone, not the raw token. Index `idx_revoked_tokens_expires_at` supports expiration cleanup. Revocation records are keyed by token ID and do not require a user foreign key.

### Catalog initialization

Spring Boot SQL initialization runs `db/seed/training_types.sql` when `spring.sql.init.mode=always`. The shared configuration defers SQL initialization until after JPA initialization. The script populates the fixed catalog idempotently. The staging and production profiles require the catalog to be provisioned beforehand. There is no public CRUD API for training types.

| ID | Training type |
|---:|---|
| 1 | Cardio |
| 2 | Strength |
| 3 | Yoga |

Verify using PostgreSQL:

```sql
SELECT training_type_id, training_type_name
FROM public.training_types
ORDER BY training_type_id;
```

The original in-memory JSON demo-data loader is not required. Profiles and trainings are created through REST operations, application use cases or test fixtures.

## Authentication and business rules

- The four public operations are trainer registration, trainee registration, login and self-reactivation. The other 15 operations require a valid Bearer access token.
- Usernames use `FirstName.LastName` with numerical suffixes on collisions and are globally unique. Usernames remain immutable when a profile is updated.
- Initial credentials are generated using `SecureRandom`; passwords are stored as salted BCrypt hashes (strength 12). Registration returns the initial password and an access token.
- `AuthenticationGuard` enforces application-level role and ownership rules. Authentication is handled by Spring Security; the old HTTP Basic flow and custom credentials argument resolver have been removed.
- Regular authentication requires valid credentials and an active, unlocked profile. Inactive or locked users cannot use regular protected operations.
- Password changes require a valid JWT for an active user, verify the current password, reject unchanged or invalid passwords and store the new hash. New passwords require at least 10 characters and must not exceed BCrypt's 72 UTF-8 byte limit.
- Password changes update the password hash and token version atomically, with the previous hash/version checked to prevent stale updates.
- Profile updates preserve IDs, username and password hash. Active status may be updated; trainer specialization is not editable through profile update. Actual status transitions invalidate previously issued access tokens.
- Inactive users cannot reactivate their profiles through regular profile updates or by using old tokens. Use `POST /api/auth/reactivate` with the user's own credentials. The account must not be locked. Reactivation returns HTTP 200 with no body; perform a new login afterward. Repeated reactivation when already active returns HTTP 409.
- The status endpoints require Bearer authentication and the appropriate role and ownership. A deactivated account cannot continue using its previous access tokens.
- Training creation is restricted to the authenticated trainer. The training type is derived from trainer specialization. The REST duration is expressed in whole minutes and persisted as whole seconds.
- Training searches are scoped to the authenticated profile, with inclusive dates, case-insensitive partial participant names and an optional training type ID for trainee searches.
- Assignment updates replace the complete trainer set. An empty list clears assignments. Missing trainers cause rejection before changes are made; a transaction and pessimistic lock coordinate replacement.
- Profile responses omit password hashes; sensitive DTO string representations redact credentials. Handle registration credentials and access tokens securely and use TLS outside local development.

## Spring Security

### Security architecture

Spring Security uses two ordered servlet filter chains. The dedicated Actuator chain exposes only the configured read-only management endpoints. The main chain disables HTTP Basic, form login, session-based logout, HTTP session creation for security and request caching. It uses the Bearer resource server integration and a custom REST logout operation. CSRF protection is disabled for this stateless API, which does not depend on automatic cookie-based authentication. CORS applies to API requests only.

| Component | Responsibility |
|---|---|
| `SecurityConfig` | Ordered filter chains, authorization rules, BCrypt and authentication managers |
| `GymUserDetailsService`, `GymPrincipal` | User, role, status and security principal resolution |
| `BruteForceAuthenticationManager` | Transactional credential attempt handling and temporary locks |
| `JwtConfig`, `JwtProperties`, `JwtTokenIssuer` | Signing key, encoding, decoding, claims and token issuance |
| `GymJwtAuthenticationConverter` | Revocation, active status, identity, role, version and lock checks before creating the authenticated principal |
| `UserAuthenticator`, `ReactivationAuthenticator`, `AccessTokenIssuer` | Application output ports for security adapters |
| `LoginUseCase`, `RegistrationUseCase`, `PasswordChangeUseCase`, `LogoutUseCase` | Application-level security operations accessed through the facade |
| `RevokedTokenDao`, `JpaRevokedTokenDao` | Persistent access token revocation and expiration cleanup |
| `RevokedTokenCleanupService`, `RevokedTokenCleanupScheduler` | Expired revocation cleanup use case and scheduled adapter |
| `CorsProperties`, `CorsConfig` | Exact-origin API CORS policy |
| `SecurityExceptionHandler`, `GlobalExceptionHandler` | Security and application HTTP error responses |

### JWT access tokens

Registration and successful login issue HS256 signed JWTs with a default lifetime of 15 minutes. The signing key must be valid Base64 decoding to at least 256 bits. The resource server validates the signature and required claims, then checks persisted account state before granting access. Tokens are signed, not encrypted; never store secrets in JWT claims.

| Claim | Purpose |
|---|---|
| `iss`, `aud` | Configured issuer and audience |
| `sub` | User ID |
| `username`, `role` | Account identity and role |
| `iat`, `exp` | Issuance and expiration |
| `jti` | Unique token identifier |
| `token_use` | Access token marker; must equal `access` |
| `ver` | Persisted account token version |

The decoder uses zero configured timestamp clock tolerance and checks that the original claim set includes `iat` before invoking the default claim mapper, preventing an absent issuance timestamp from being synthesized during conversion. The authentication converter rejects revoked tokens, inactive or locked users, and identity, role or token-version mismatches. A valid signature alone is not sufficient. After a password or active status change, tokens carrying the previous version remain invalid even if the account is subsequently reactivated. Access tokens expire normally; obtain a new one through login. Refresh tokens are not implemented in this module.

### Brute-force protection

- Three failed credential attempts trigger a temporary five-minute account lock.
- Login and reactivation share persisted attempt state. The transactional authentication manager coordinates requests for the same known user to avoid lost concurrent failure updates.
- A successful credential authentication clears the failure state. After the lock expires, failed attempts start a new count. Additional failures during an active lock do not extend it.
- Unknown users do not create database attempt rows. Public authentication failures return a generic HTTP 401 response rather than disclosing whether credentials or account state caused rejection.
- Temporarily locked users cannot bypass the restriction using a previously issued JWT or the reactivation operation. After expiration, an otherwise valid, non-revoked token may be accepted again if its version still matches.

### Logout and expiration cleanup

`POST /api/auth/logout` requires the current Bearer access token. The application extracts its verified `jti` and expiration, persists the revocation and returns HTTP 200 with no body. Future requests with that token receive HTTP 401, including a repeated logout attempt. The DAO inserts revocations idempotently, so concurrent requests authenticated before revocation is committed may both succeed.

Logout revokes the current token only. Other valid tokens from the same user remain usable, the user's active status and token version are unchanged, and a new login is allowed. It does not cancel requests already authorized before revocation. The revocation table survives application restarts.

The scheduled cleanup runs with a fixed delay of 600000 ms (ten minutes) by default and deletes entries strictly older than the current UTC time minus the one-minute retention buffer. It is disabled in the test profile. The buffer is coordinated with the JWT timestamp validation tolerance; if the tolerance changes, review retention and keep clocks synchronized. Do not delete active revocations or disable cleanup without an operational plan.

Inspect local development state without revealing raw credentials or tokens:

```sql
SELECT user_id, user_name, active, token_version
FROM public.users
WHERE user_name = 'Emily.Smith';

SELECT user_id, failed_attempts, locked_until
FROM public.login_attempts;

SELECT token_id, expires_at
FROM public.revoked_tokens
ORDER BY expires_at DESC;
```

## REST API

Base URL: `http://localhost:8080/api`. All 19 successful operations currently return HTTP 200; operations marked empty have no response body. Role and owner labels in the table also require Bearer authentication.

| # | Method | Path | Authentication | Success response |
|---:|---|---|---|---|
| 1 | POST | `/trainees` | Public | Generated credentials and JWT |
| 2 | POST | `/trainers` | Public | Generated credentials and JWT |
| 3 | POST | `/auth/login` | Public (credentials) | JWT access token |
| 4 | PUT | `/auth/password` | Bearer | Empty |
| 5 | GET | `/trainees/{username}` | Trainee owner | Profile |
| 6 | PUT | `/trainees/{username}` | Trainee owner | Updated profile |
| 7 | DELETE | `/trainees/{username}` | Trainee owner | Empty |
| 8 | GET | `/trainers/{username}` | Trainer owner | Profile |
| 9 | PUT | `/trainers/{username}` | Trainer owner | Updated profile |
| 10 | GET | `/trainees/{username}/unassigned-trainers` | Trainee owner | Trainer array |
| 11 | PUT | `/trainees/{username}/trainers` | Trainee owner | Trainer array |
| 12 | GET | `/trainees/{username}/trainings` | Trainee owner | Training array |
| 13 | GET | `/trainers/{username}/trainings` | Trainer owner | Training array |
| 14 | POST | `/trainings` | Trainer | Empty |
| 15 | PATCH | `/trainees/{username}/status` | Trainee owner | Empty |
| 16 | PATCH | `/trainers/{username}/status` | Trainer owner | Empty |
| 17 | GET | `/training-types` | Bearer | Catalog array |
| 18 | POST | `/auth/reactivate` | Public (credentials) | Empty |
| 19 | POST | `/auth/logout` | Bearer | Empty |

`GymFacade` remains the application entry point for use cases. Its Java-only `selectTraining` operation is not exposed as an additional HTTP endpoint.

### Register profiles

```bash
curl -i -X POST http://localhost:8080/api/trainees \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Emily","lastName":"Smith","dateOfBirth":"2000-05-15","address":"Culiacan"}'

curl -i -X POST http://localhost:8080/api/trainers \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Daniel","lastName":"Smith","specializationId":1}'
```

Registration returns five fields: `username`, `password`, `accessToken`, `tokenType` (Bearer) and `expiresIn` (seconds; 900 by default). Use the actual generated username (a collision may add a suffix). Registration and login responses use `Cache-Control: no-store`.

### Authenticate and retrieve a profile

Login is now a JSON POST request, not a GET request with HTTP Basic. Use Postman or Swagger UI to submit the actual username and password through `POST /api/auth/login`. The body format is:

```json
{
  "username": "Emily.Smith",
  "password": "<current-password>"
}
```

The response format is:

```json
{
  "accessToken": "<signed-access-token>",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

In a local terminal, paste the access tokens from registration or login responses into shell variables without putting the raw values in shell history (Bash or Zsh):

```bash
printf 'Trainee access token: '
read -rs TRAINEE_TOKEN
printf '\nTrainer access token: '
read -rs TRAINER_TOKEN
printf '\n'

curl -i http://localhost:8080/api/trainees/Emily.Smith \
  -H "Authorization: Bearer $TRAINEE_TOKEN"

curl -i http://localhost:8080/api/training-types \
  -H "Authorization: Bearer $TRAINER_TOKEN"
```

Use actual profile names and valid tokens. Do not copy full tokens into logs, commits or screenshots. Run `unset TRAINEE_TOKEN TRAINER_TOKEN` when finished.

### Request body reference

The following JSON examples are illustrative; use actual profile names and credentials. Optional trainee address and birth date may be omitted at registration. Do not use the example password in a real account.

| Operation | JSON body |
|---|---|
| Login / reactivate | `{"username":"Emily.Smith","password":"<current-password>"}` |
| Change password | `{"currentPassword":"<current-password>","newPassword":"<new-password>"}` |
| Logout | No body; Bearer token only |
| Update trainee | `{"firstName":"Emily","lastName":"Johnson","dateOfBirth":"2000-05-15","address":"Mazatlan","isActive":true}` |
| Update trainer | `{"firstName":"Daniel","lastName":"Johnson","isActive":true}` |
| Change status | `{"isActive":false}` |
| Replace assignments | `{"trainers":[{"username":"Daniel.Smith"}]}` |
| Clear assignments | `{"trainers":[]}` |
| Add training | `{"traineeUsername":"Emily.Smith","trainerUsername":"Daniel.Smith","trainingName":"Morning Cardio","trainingDate":"2026-12-15","trainingDuration":60}` |

### Assign trainers and add a training

```bash
curl -i -X PUT http://localhost:8080/api/trainees/Emily.Smith/trainers \
  -H "Authorization: Bearer $TRAINEE_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"trainers":[{"username":"Daniel.Smith"}]}'

curl -i -X POST http://localhost:8080/api/trainings \
  -H "Authorization: Bearer $TRAINER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"traineeUsername":"Emily.Smith","trainerUsername":"Daniel.Smith","trainingName":"Morning Cardio","trainingDate":"2026-12-15","trainingDuration":60}'
```

### Search trainings

```bash
curl -i --get http://localhost:8080/api/trainees/Emily.Smith/trainings \
  -H "Authorization: Bearer $TRAINEE_TOKEN" \
  --data-urlencode 'fromDate=2026-12-01' \
  --data-urlencode 'toDate=2026-12-31' \
  --data-urlencode 'trainerName=Daniel' \
  --data-urlencode 'trainingTypeId=1'

curl -i --get http://localhost:8080/api/trainers/Daniel.Smith/trainings \
  -H "Authorization: Bearer $TRAINER_TOKEN" \
  --data-urlencode 'traineeName=Emily'
```

All search filters are optional. Dates use ISO `YYYY-MM-DD`; training duration in responses is in minutes. Results are ordered by training date and ID descending.

### Change password, reactivate and logout

Password change uses `PUT /api/auth/password` with a valid Bearer token and both current and new password fields; the old tokens become invalid. Log in again with the new password to obtain a replacement token.

Self-reactivation uses `POST /api/auth/reactivate` with the same JSON credentials format as login and no Authorization header. It is intended for inactive accounts with valid credentials that are not locked. Login after reactivation to obtain a fresh access token.

Logout does not require a JSON body:

```bash
curl -i -X POST http://localhost:8080/api/auth/logout \
  -H "Authorization: Bearer $TRAINEE_TOKEN"

# Expected: HTTP 401, because this token is now revoked
curl -i http://localhost:8080/api/trainees/Emily.Smith \
  -H "Authorization: Bearer $TRAINEE_TOKEN"
unset TRAINEE_TOKEN
```

To verify independent sessions, obtain two tokens for the same active user, revoke one and check that only the revoked token is rejected.

### Error handling

| HTTP status | Meaning |
|---|---|
| 400 | Invalid input, malformed JSON or invalid filters |
| 401 | Missing or invalid credentials, expired/revoked/stale tokens, inactive or locked account; Bearer challenge where applicable |
| 403 | Role or ownership violation, or rejected CORS request |
| 404 | Required resource not found |
| 405 | HTTP method not supported |
| 409 | Requested status conflicts with the current state after successful authentication |
| 500 | Unexpected server error |

Application and authentication errors use `application/problem+json`. CORS rejections may be plain-text HTTP 403 from Spring's CORS processor; requests rejected before the logging filter or MVC may not have the application error envelope. A validation failure may include an `errors` map from field names to lists of messages. Example:

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid",
  "instance": "/api/trainees",
  "errors": {"firstName": ["must not be blank"]}
}
```

The `X-Transaction-Id` response header correlates HTTP requests with application logs. Error details and exact response schemas can be inspected in the generated specification.

## CORS

Cross-Origin Resource Sharing is configured centrally by `CorsProperties` and `CorsConfig`, integrated explicitly with the main Spring Security filter chain. Preflight is processed before JWT authentication; there is no global unauthenticated OPTIONS allowance. A non-preflight request continues through the regular security rules.

| Configuration | Value |
|---|---|
| Mapped paths | `/api/**` |
| Allowed origins | Exact HTTP/HTTPS origins via `CORS_ALLOWED_ORIGINS` |
| Local / dev fallback | `http://localhost:3000`, `http://localhost:5173` |
| Staging / prod fallback | No allowed cross-origin frontend until configured |
| Allowed methods | GET, POST, PUT, PATCH, DELETE |
| Allowed request headers | Authorization, Content-Type, Accept |
| Exposed response headers | X-Transaction-Id, WWW-Authenticate |
| Cookie credentials | Disabled |
| Preflight cache | 3600 seconds |
| Swagger / Actuator | No API CORS mapping |

Origin configuration uses a comma-separated list. Include scheme, host and non-default port as needed; do not include URL paths, trailing slashes, wildcard origins or credentials. For deployment, use the exact authorized HTTPS frontend origins. CORS is enforced by browsers and does not replace authentication or authorization; non-browser clients can send requests without an Origin header.

### Verify CORS from the terminal

Run the app with a local profile and the default permitted origin (or substitute your configured origin):

```bash
# Valid preflight: HTTP 200, no JWT needed
curl -i -X OPTIONS http://localhost:8080/api/training-types \
  -H 'Origin: http://localhost:3000' \
  -H 'Access-Control-Request-Method: GET' \
  -H 'Access-Control-Request-Headers: Authorization'

# Untrusted preflight: HTTP 403
curl -i -X OPTIONS http://localhost:8080/api/training-types \
  -H 'Origin: https://untrusted.example.com' \
  -H 'Access-Control-Request-Method: GET'

# Allowed origin alone is not authentication: HTTP 401
curl -i http://localhost:8080/api/training-types \
  -H 'Origin: http://localhost:3000'
```

Obtain a fresh valid JWT and save it in a temporary shell variable:

```bash
read -rs TOKEN

# HTTP 200; includes Access-Control-Allow-Origin
curl -i http://localhost:8080/api/training-types \
  -H 'Origin: http://localhost:3000' \
  -H "Authorization: Bearer $TOKEN"

# HTTP 403 even with a valid token
curl -i http://localhost:8080/api/training-types \
  -H 'Origin: https://untrusted.example.com' \
  -H "Authorization: Bearer $TOKEN"

# HTTP 200 without Origin (ordinary API client)
curl -i http://localhost:8080/api/training-types \
  -H "Authorization: Bearer $TOKEN"
unset TOKEN
```

These checks inspect server response headers and HTTP status codes; curl itself does not enforce browser CORS.

## OpenAPI and Swagger UI

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Springdoc generates the contract from controllers, DTO annotations and Spring MVC mappings. `OpenApiConfig` configures metadata and the HTTP Bearer JWT scheme (`bearerAuth`); `OpenApiDocumentationConfig` registers reusable error responses, the problem schema and transaction header. The Springdoc Web MVC UI starter supplies the generated documentation and bundled Swagger UI. No manually registered web context or custom server is needed.

Use **Authorize** to enter the raw access token for protected operations; Swagger UI constructs the Bearer header. Registration, login and reactivation do not require an existing token. Clear an expired or revoked token from Swagger UI before requesting a new one. Avoid exposing passwords or Authorization headers in screenshots.

```bash
# Optional: jq is required for this command.
curl -fsS http://localhost:8080/v3/api-docs | jq '[.paths[] | to_entries[] | select(.key | IN("get","post","put","patch","delete"))] | length'
```

Expected operation count: **19**. Export the live specification for delivery evidence if needed.

## Actuator and monitoring

The management HTTP server listens on loopback (`127.0.0.1`) using port 8081 by default. The exposed endpoints are read-only; others are unavailable by default.

| Endpoint | Purpose |
|---|---|
| `/actuator/health` | Application and custom health status |
| `/actuator/info` | Application name and description |
| `/actuator/metrics` | Meter names and individual metrics |
| `/actuator/prometheus` | Prometheus scrape format |

```bash
curl -fsS http://localhost:8081/actuator/health
curl -fsS http://localhost:8081/actuator/info
curl -fsS http://localhost:8081/actuator/metrics
curl -fsS http://localhost:8081/actuator/prometheus | grep -E '^gym_'
```

### Custom health indicators

| Indicator | Purpose |
|---|---|
| `TrainingCatalogHealthIndicator` | Verifies the expected training type catalog |
| `DatabaseSchemaHealthIndicator` | Checks the eight required tables in the public schema |
| `ConnectionPoolHealthIndicator` | Checks HikariCP pool availability |

Staging and production hide internal health details. The management server is intentionally local-only; a remote Prometheus deployment must use approved private networking and access controls rather than exposing the management port publicly.

### Custom metrics

| Micrometer name | Type | Tags | Semantics |
|---|---|---|---|
| `gym.registrations` | Counter | profile=trainer/trainee | Successful registrations after transaction commit |
| `gym.users` | Gauge | status=active/inactive | Current persisted user counts |
| `gym.profiles` | Gauge | profile=trainer/trainee | Current persisted profile counts |
| `gym.trainings` | Gauge | — | Current persisted training count |
| `gym.training.creation` | Timer | outcome=success/failure/unknown | Creation service execution duration and count, classified by transaction outcome |

The registry also tags metrics with `application=gym-system`. Counters and timers are process-local and reset after restart. Gauges query PostgreSQL at collection time and reflect current database state; a failed query is reported as NaN rather than zero.

The training timer measures the service method body, not total HTTP latency or time spent committing. A successful return is classified after transaction completion when a transaction is active. Rollbacks count as failures; indeterminate outcomes use `unknown`. Events rejected before entering the training service are not counted by this timer.

Examples:

```bash
curl -fsS 'http://localhost:8081/actuator/metrics/gym.registrations?tag=profile:trainer'
curl -fsS 'http://localhost:8081/actuator/metrics/gym.users?tag=status:active'
curl -fsS 'http://localhost:8081/actuator/metrics/gym.training.creation?tag=outcome:success'
curl -fsS http://localhost:8081/actuator/prometheus | grep -E '^gym_'
```

The Prometheus text endpoint is available without installing a separate Prometheus server. To store time series or build dashboards, configure an external collector with network access to this management endpoint.

## Testing and code coverage

The suite uses JUnit Jupiter and Mockito for isolated unit tests, Spring MockMvc for HTTP scenarios and real Spring/Hibernate/PostgreSQL integration tests. Test fixtures create controlled data; integration tests use `@ActiveProfiles("test")` and `.env.test`, reset database state between scenarios and run sequentially.

| Test area | Representative tests |
|---|---|
| Domain validation | `TrainingValidationServiceTest`, `PasswordValidationServiceTest` |
| Application services | `TrainerServiceTest`, `TraineeServiceTest`, `TrainingServiceTest` |
| Credentials and security | `AuthenticationGuardTest`, `UserCredentialsServiceTest`, `BCryptPasswordEncoderAdapterTest`, `SensitiveDtoTest`, `SpringSecurityAuthenticationAdaptersTest`, login, registration, password-change and reactivation tests |
| Persistence | `JpaTrainerDaoIntegrationTest`, `JpaTraineeDaoIntegrationTest`, `JpaTrainingDaoIntegrationTest`, `JpaUserDaoIntegrationTest` |
| End-to-end Java use cases | `GymFacadeIntegrationTest` |
| Configuration and catalog | `ConfigIntegrationTest` |
| REST registration and authentication | `RestRegistrationAuthenticationIntegrationTest` |
| REST profiles, assignments and trainings | MockMvc integration scenarios |
| HTTP logging and API documentation | Transaction tracing, credential redaction and OpenAPI contract checks |
| Application lifecycle | `MainTest` |
| Actuator | `ActuatorIntegrationTest` and custom health indicator tests |
| Custom metrics | `MicrometerRegistrationMetricsTest`, `GymGaugeMetricsTest`, `MicrometerTrainingMetricsTest`, `MetricsIntegrationTest` |
| Authentication coverage | `AuthenticationCoverageIntegrationTest`: four public endpoints, 15 protected operations checked for missing/invalid JWTs and unsupported Basic authentication |
| Brute-force protection | `LoginAttemptPropertiesTest`, `LoginAttemptServiceTest`, `BruteForceProtectionIntegrationTest` |
| JWT signature, configuration and account state | `JwtPropertiesTest`, `JwtConfigTest`, `JwtTokenIssuerTest`, `GymJwtAuthenticationConverterTest`, `JwtTokenVersionIntegrationTest` |
| Reactivation | `ReactivationServiceTest` and HTTP integration scenarios |
| Logout and cleanup | `LogoutServiceTest`, `GymJwtRevocationTest`, `JpaRevokedTokenDaoIntegrationTest`, `RevokedTokenCleanupServiceTest`, `RevokedTokenCleanupSchedulerTest`, `LogoutIntegrationTest` |
| CORS | `CorsPropertiesTest`, `CorsConfigTest`, `CorsIntegrationTest` |
| API contract | `OpenApiIntegrationTest`: Bearer-only scheme, public/protected operations, 19 operations and logout contract |

Coverage includes invalid credentials, inactive profile authentication restrictions, secure self-reactivation, role and ownership checks, username collisions, password updates, activation/deactivation, cascade deletion, dynamic search criteria, many-to-many assignments, duration conversion and catalog initialization.

Additional regression tests verify that inactive users cannot access protected resources, change passwords or reactivate their profiles through regular profile updates. Self-reactivation is tested for valid credentials, invalid credentials, incorrect roles and ownership violations.

Authentication regression tests retain coverage of password changes, inactive profiles, role restrictions and self-reactivation. Security tests also cover three-attempt locking, expiration, concurrent failures, shared lock state, token-version changes, token reuse after logout, isolation between sessions and revocation expiry. CORS tests cover allowed and disallowed origins, methods and headers, credential-free preflight, JWT enforcement, revoked tokens and ordinary requests without Origin. The metrics tests cover commit and rollback behavior.

Manual verification includes registration and login, password and status invalidation, revocation persistence in PostgreSQL, independent access tokens for the same account and curl preflight/actual request scenarios. Automated and manual checks passed during Spring Security feature development. The final feature-stage JaCoCo report is recorded below; repeat verification after integration if the code changes.

### Run tests

```bash
# Compile production and test code
mvn clean test-compile

# Unit tests only
mvn -Dtest='*Test,!*IntegrationTest,!ConfigTest' test

# Targeted Spring Security integration tests
mvn -Dtest=JwtTokenVersionIntegrationTest,BruteForceProtectionIntegrationTest,LogoutIntegrationTest,AuthenticationCoverageIntegrationTest,CorsIntegrationTest,OpenApiIntegrationTest test

# Security configuration and adapter unit tests
mvn -Dtest=JwtPropertiesTest,JwtConfigTest,LoginAttemptPropertiesTest,GymJwtAuthenticationConverterTest,SpringSecurityAuthenticationAdaptersTest,RevokedTokenCleanupSchedulerTest test

# CORS unit tests
mvn -Dtest=CorsPropertiesTest,CorsConfigTest test

# All tests (requires PostgreSQL and .env.test)
mvn clean test

# All tests and JaCoCo report
mvn clean verify
```

Surefire results: `target/surefire-reports/`.

JaCoCo HTML report: `target/site/jacoco/index.html`.

```bash
# macOS
open target/site/jacoco/index.html
```

### Historical REST-module results — December 20, 2026

The following measurements were recorded in the prior REST module after implementing active profile restrictions and secure self-reactivation. They are historical and are **not** the coverage of the current Spring Security revision. Run `mvn clean verify` to obtain the current results.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 6,266 / 6,443 | 97.25% |
| Lines | 1,423 / 1,474 | **96.54%** |
| Branches | 306 / 332 | 92.17% |
| Methods | 392 / 416 | 94.23% |
| Classes | 106 / 107 | 99.07% |

### Spring Boot results — December 22, 2026

The historical JaCoCo report for the Spring Boot migration records the following totals. Percentages are calculated from the covered and total counts.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 6,338 / 6,488 | 97.69% |
| Lines | 1,370 / 1,414 | **96.89%** |
| Branches | 328 / 355 | 92.39% |
| Methods | 403 / 422 | 95.50% |
| Classes | 109 / 110 | 99.09% |

In that historical report, the application and web security packages, configuration and custom health indicators reported 100% instruction and branch coverage. The application service package reported 98% instruction coverage and 100% branch coverage. These figures predate the new Spring Security implementation.

### Coverage evolution

| Metric | Hibernate release | REST v3.0.0 (December 15, 2026) | Authentication fix (December 20, 2026) | Spring Boot (December 22, 2026) | Spring Security (December 24, 2026) |
|---|---:|---:|---:|---:|---:|
| Line coverage | 96.53% | 96.51% | 96.54% | 96.89% | **97.42%** |
| Branch coverage | 93.33% | 91.98% | 92.17% | 92.39% | **92.11%** |

The authentication fix introduces additional unit and integration tests for inactive profiles, password change restrictions, secure self-reactivation and authorization checks.

The REST module adds a substantially larger HTTP and infrastructure surface. Coverage includes generated mapper code where reported by JaCoCo.

Test counts and pass/fail totals must be verified using the corresponding Surefire reports. Coverage is an indicator of exercised code, not proof of correctness or absence of security defects.

### Spring Security results — December 24, 2026

The supplied JaCoCo report after the final focused security tests, strict `iat` validation correction and constructor-injection refactoring records the following totals. Percentages are calculated from covered and total counts, rather than the rounded integer labels in the HTML report.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 8,050 / 8,228 | 97.84% |
| Lines | 1,664 / 1,708 | **97.42%** |
| Branches | 467 / 507 | **92.11%** |
| Methods | 464 / 486 | 95.47% |
| Classes | 139 / 140 | 99.29% |
| Complexity | 680 / 742 | 91.64% |

Selected security-related package percentages as displayed by JaCoCo (whole percentages):

| Package | Instructions | Branches |
|---|---:|---:|
| `application.security` | 100% | 100% |
| `application.service` | 99% | 95% |
| `infrastructure.security` | 97% | 98% |
| `infrastructure.config` | 99% | 92% |
| `infrastructure.web.security` | 100% | N/A |
| `infrastructure.scheduling` | 100% | 100% |
| `infrastructure.persistence.dao.jpa` | 99% | 100% |

The focused cleanup scheduler tests exercise delegation without enabling background timers in the test profile. JWT tests cover invalid signatures, missing and invalid required claims, invalid secrets, and persisted identity, token version, lock and revocation checks. The reported coverage includes generated code where JaCoCo reports it; a target of 100% is not imposed on every component.

### Spring Security requirements and delivery verification

The seven Spring Security requirements have been implemented and validated during feature development.

| Requirement | Implementation |
|---|---|
| Protect business operations | Ordered Spring Security filter chains; four public and 15 protected operations |
| Hash and salt passwords | BCrypt with strength 12 |
| Login functionality | JSON POST login with credential verification |
| Brute-force protection | Three failed attempts, five-minute persistent lock |
| Logout | Protected REST logout, persisted per-token revocation and scheduled cleanup |
| Bearer JWT on login and registration | Signed access token issuance and database-backed validation |
| CORS | Explicit cross-origin policy and preflight handling |

The current coverage figures are recorded above from the December 24, 2026 report following the constructor-injection refactoring and successful regression build. The total test execution count is not inferred from JaCoCo, and the final integrated revision must still be verified using the actual Surefire and JaCoCo reports.

Before publishing the final integrated revision and creating the release tag:

```bash
mvn clean verify
git status --short
git diff --check
git check-ignore .env .env.test
git ls-files -- .env .env.test
git log --graph --oneline --decorate -25
```

Use `target/surefire-reports/` for actual test counts and failures, and `target/site/jacoco/index.html` for the latest coverage percentages. Do not reuse previous release coverage as the current result.

## Logging

SLF4J and Logback provide parameterized logging, configured in `src/main/resources/logback.xml`.

| Level | Purpose |
|---|---|
| DEBUG | Service requests, DAO operations and authentication outcomes |
| INFO | Application lifecycle and infrastructure initialization |
| WARN | Rejected access and relevant abnormal conditions |
| ERROR | Startup, configuration and persistence failures |

HTTP requests passing through `RequestLoggingFilter` receive a UUID transaction ID stored in SLF4J MDC and returned as `X-Transaction-Id`. Request method, sanitized path, selected query parameter names, response status and elapsed time are recorded. `HttpBodyLoggingAdvice` logs safe summaries rather than raw request or response bodies. MDC is cleared after request processing; non-HTTP operations may show `txId=N/A`.

Passwords, hashes, initial credentials, signing secrets and raw JWTs or Authorization headers must not be written to logs. Avoid logging raw token IDs where not needed. Security components use generic authentication rejection messages. Avoid enabling SQL parameter binding traces in environments containing real user data. SQL statement logging can be useful locally but should be disabled or reduced in deployed environments.

## Troubleshooting

| Symptom | Check |
|---|---|
| Connection refused | Start the native PostgreSQL service or check `docker compose ps`; verify host and port. |
| Password authentication failed | Check role credentials against the existing PostgreSQL instance; changing `.env` alone does not change database passwords. |
| Database does not exist | Provision the database for the selected profile. |
| Schema validation failed | Check DDL mode and existing schema; use `update` only for local development or apply explicit migrations. |
| Training type not found | Verify `spring.sql.init.mode` / `DB_INIT_MODE`, the seed SQL, and catalog rows. |
| Tests refuse to start | Verify the active test profile, required `.env.test`, fixed `gym_system_test` database, isolated credentials, JWT signing secret and actual PostgreSQL target. |
| No JaCoCo report | Run `mvn clean verify` and check JaCoCo configuration in `pom.xml`. |
| HTTP connection refused | Run `mvn spring-boot:run`, confirm `SERVER_PORT` and check Tomcat startup logs. |
| Swagger UI or specification unavailable | Confirm the running build, Springdoc starter, and `/v3/api-docs`. |
| Duplicate SQL messages | Set `HIBERNATE_SHOW_SQL=false` when using the `org.hibernate.SQL` logger. |
| UnknownHostException: `${DB_HOST}` | Verify the imported .env for local/dev or supply the required deployment variables for stg/prod. |
| Missing table or unexpectedly missing user | Verify effective `DB_NAME`, host, port and `SELECT current_database(), current_schema();` in pgAdmin. Local and dev can point to the same database when using the shared .env. |
| JWT secret startup error | Generate a valid Base64 secret decoding to at least 32 bytes and supply the correct environment-specific value. |
| Login returns HTTP 401 | Ensure no stale Authorization header is present; check the correct database, credentials, active state and `login_attempts.locked_until`. Avoid repeated attempts during a lock. |
| Protected request returns HTTP 401 | Check Bearer scheme, signature, expiration, account lock/active state, token version and logout revocation. Obtain a fresh token when appropriate. |
| Reactivation returns HTTP 409 | The profile is already active. Use regular login instead. |
| Logout token still rejected after login | Logout invalidates the original token permanently until expiration; use the newly issued token. |
| Cross-origin request returns HTTP 403 | Verify exact `CORS_ALLOWED_ORIGINS`, requested method and preflight headers. A valid JWT does not override CORS. |
| Preflight succeeds but API returns HTTP 401 | CORS permission does not authenticate the actual request; supply a valid Bearer token. |
| Revoked-token table missing in staging/production | Apply the reviewed schema migration before starting with `ddl-auto=validate`. |
| Management endpoint unreachable | Ensure the application is running, use `127.0.0.1:8081`, and check `MANAGEMENT_PORT`. |
