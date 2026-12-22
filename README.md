# Gym System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Build](https://img.shields.io/badge/Build-Maven-C71A36)
![API](https://img.shields.io/badge/REST-17%20endpoints-blue)
![Actuator](https://img.shields.io/badge/Monitoring-Actuator-6DB33F)
![Prometheus](https://img.shields.io/badge/Metrics-Prometheus-E6522C)
![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-96.89%25-brightgreen)
![Branch Coverage](https://img.shields.io/badge/Branch%20Coverage-92.39%25-brightgreen)

A Gym CRM REST API developed as part of the **EPAM Java Specialization Program — Spring Boot module**. It manages trainer and trainee profiles, training sessions and trainer assignments using Spring Boot, Spring MVC, embedded Apache Tomcat, PostgreSQL and Hibernate ORM.

The Spring Boot migration builds on the REST v3.0.0 implementation. It replaces manual server bootstrap and persistence configuration with Spring Boot auto-configuration, introduces Actuator, custom health indicators and Prometheus metrics, and supports separate local, development, staging, production and isolated testing environments.

The project follows hexagonal architecture, preserves its 17 REST operations and retains its existing HTTP Basic authentication, role checks, ownership checks, validation, standardized errors and transaction-correlated logging. The current development branch is `feature/spring-boot`; the latest recorded JaCoCo coverage is documented below. Release tags remain subject to final verification.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Spring profiles](#spring-profiles)
- [Database model](#database-model)
- [Authentication and business rules](#authentication-and-business-rules)
- [REST API](#rest-api)
- [OpenAPI and Swagger UI](#openapi-and-swagger-ui)
- [Actuator and monitoring](#actuator-and-monitoring)
- [Testing and code coverage](#testing-and-code-coverage)
- [Logging](#logging)
- [Troubleshooting](#troubleshooting)

## Features

- Public trainer and trainee registration with generated unique credentials.
- HTTP Basic authentication with active profile validation and password changes with BCrypt hashing.
- Secure self-reactivation with credential, role and ownership validation.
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

The project follows **Hexagonal Architecture (Ports and Adapters)**. Domain models are independent of JPA, and persistence adapters translate between domain objects and database entities.

```mermaid
flowchart TD
    Client[HTTP client / Swagger UI] --> Tomcat[Embedded Tomcat]
    Tomcat --> Filter[Request logging filter / MDC]
    Filter --> MVC[Spring MVC DispatcherServlet]
    MVC --> Controllers[REST controllers]
    MVC --> Errors[Global exception handler]
    MVC --> Resolver[Authentication argument resolver]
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
| Infrastructure | REST controllers, DTOs, argument resolvers, logging, OpenAPI, JPA entities, DAO adapters, mappers, converters, BCrypt, monitoring adapters and Spring configuration |

Design principles include dependency inversion, dependency injection, Facade, DAO, separation of concerns, SOLID, KISS and DRY. Hibernate dirty checking manages changes to managed entities; JPQL handles fixed queries and the JPA Criteria API builds dynamic training searches.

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
| Spring Security Crypto | BCrypt password hashing; no full Spring Security filter chain |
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
    │       ├── db/seed/training_types.sql
    │       ├── application.properties
    │       ├── application-local.properties
    │       ├── application-dev.properties
    │       ├── application-stg.properties
    │       ├── application-prod.properties
    │       └── logback.xml
    └── test/
        ├── java/com/epam/training/
        │   ├── application/
        │   ├── domain/
        │   ├── infrastructure/
        │   └── support/
        └── resources/
            ├── application-test.properties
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
git switch feature/spring-boot
```

After integration, use the branch or release tag published by the repository maintainer.

### 2. Configure the environment

Copy the sanitized templates in the project root:

```bash
cp .env.example .env
cp .env.test.example .env.test
```

Replace the example usernames and passwords with your actual local PostgreSQL credentials. The recommended example roles are `gym_app` and `gym_test`; create them first or use the corresponding existing local roles. Never commit actual credentials.

Local development `.env`:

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
HIBERNATE_DEFAULT_SCHEMA=public
HIBERNATE_JDBC_TIME_ZONE=UTC
DB_INIT_MODE=always
SERVER_PORT=8080
MANAGEMENT_PORT=8081
```

Test `.env.test`:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=gym_system_test
DB_USER=gym_test
DB_PASSWORD=your_test_password
```

Spring Boot imports `.env` only with the local profile, and `.env.test` only with the test profile. The latter is required. The test profile fixes the pool settings, schema generation and SQL initialization. Environment variables have higher priority than imported configuration, so check the target before running the app.

| Setting | Purpose |
|---|---|
| `SERVER_PORT` | REST server port (default 8080) |
| `MANAGEMENT_PORT` | Loopback management server port (default 8081) |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL connection target |
| `DB_USER`, `DB_PASSWORD` | Database credentials |
| `DB_POOL_*` | Local and deployment HikariCP pool settings |
| `HIBERNATE_DDL_AUTO`, `HIBERNATE_SHOW_SQL` | Local schema management and SQL output |
| `DB_INIT_MODE` | Local catalog initialization (`always` or `never`) |

Add or retain the following in `.gitignore`:

```gitignore
.env
.env.test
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

**Warning:** tests use Hibernate `create-drop` and truncate tables. Use a dedicated, disposable test database and credentials with no access to valuable data. The integration test guard checks the active profile, configured database name and actual connection before destructive operations.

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

Spring Boot loads common settings from `application.properties` and environment-specific overrides from `application-{profile}.properties`. The test profile lives under `src/test/resources`.

| Profile | Default database | Hibernate DDL | SQL seed | Default max pool | Health details |
|---|---|---|---|---:|---|
| local (default) | gym_system | update | always | 10 | always |
| dev | gym_system_dev | update | always | 10 | always |
| stg | gym_system_stg | validate | never | 15 | never |
| prod | gym_system_prod | validate | never | 20 | never |
| test | gym_system_test | create-drop | always | 5 | always |

The local DDL and seed settings can be overridden by the supported `.env` keys. These pool sizes are project defaults, not production capacity recommendations.

### Select a profile

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

For dev, stg or prod, supply the database connection explicitly. The following commands simulate the environments against the local PostgreSQL instance. Replace the username with the database owner or authorized application role.

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_USER=gym_app
printf "Database password: "
read -rs DB_PASSWORD
export DB_PASSWORD
printf "\n"

DB_NAME=gym_system_dev mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Stop the previous instance before starting another on the same ports.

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

Start the profiles individually:

```bash
DB_NAME=gym_system_stg mvn spring-boot:run -Dspring-boot.run.profiles=stg

DB_NAME=gym_system_prod mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

Check the selected profile, actual database JDBC URL and HikariCP pool name in startup logs, then query:

```bash
curl -fsS http://localhost:8081/actuator/health
```

Use a fresh terminal or clear previously exported connection variables before returning to local development so they do not override `.env`. The test profile is activated automatically by the integration test base class using `@ActiveProfiles("test")`.

## Database model

Six relational tables represent users, role-specific profiles, training sessions, the training type catalog and trainer assignments.

```mermaid
erDiagram
    USERS ||--o| TRAINERS : has
    USERS ||--o| TRAINEES : has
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

- Only trainer and trainee registration are public business endpoints. The other 15 operations require HTTP Basic authentication.
- Usernames use `FirstName.LastName` with numerical suffixes on collisions and are globally unique. Usernames remain immutable when a profile is updated.
- Initial credentials are generated using `SecureRandom`; passwords are stored as BCrypt hashes. Registration returns the initial password once in its response.
- `AuthenticationArgumentResolver` extracts credentials and `AuthenticationGuard` enforces authentication, roles and ownership. Basic authentication is encoding, not encryption; use TLS outside local development.
- Regular authentication requires valid credentials and an active profile. Inactive users receive HTTP 401 when attempting to authenticate or access regular protected operations.
- Password changes require an active profile, verify the current password, reject unchanged or invalid passwords and store the new hash. New passwords require at least 10 characters and must not exceed BCrypt's 72 UTF-8 byte limit.
- Profile updates preserve IDs, username and password hash. Active status may be updated; trainer specialization is not editable through profile update.
- Inactive users cannot reactivate their profiles through regular profile updates.
- Self-reactivation is available through the dedicated status endpoint and requires valid credentials, the appropriate role and profile ownership.
- Reactivation uses a dedicated authentication flow that verifies credentials without requiring an active profile. This flow is restricted to profile reactivation.
- Repeated activation of an already active profile returns HTTP 409. Repeated deactivation of an inactive profile returns HTTP 401.
- Training creation is restricted to the authenticated trainer. The training type is derived from trainer specialization. The REST duration is expressed in whole minutes and persisted as whole seconds.
- Training searches are scoped to the authenticated profile, with inclusive dates, case-insensitive partial participant names and an optional training type ID for trainee searches.
- Assignment updates replace the complete trainer set. An empty list clears assignments. Missing trainers cause rejection before changes are made; a transaction and pessimistic lock coordinate replacement.
- Profile responses omit password hashes; sensitive DTO string representations redact credentials. Registration credentials must be handled securely.

## REST API

Base URL: `http://localhost:8080/api`. All successful operations currently return HTTP 200; operations marked empty have no response body.

| # | Method | Path | Authentication | Success response |
|---:|---|---|---|---|
| 1 | POST | `/trainees` | Public | Generated credentials |
| 2 | POST | `/trainers` | Public | Generated credentials |
| 3 | GET | `/auth/login` | Basic | Empty |
| 4 | PUT | `/auth/password` | Basic | Empty |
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
| 17 | GET | `/training-types` | Basic | Catalog array |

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

Registration returns `username` and `password`. Use the actual generated username (a collision may add a suffix). The commands below assume the example usernames were available. Supplying only the username with `curl -u` prompts for the password rather than placing it directly in the command.

### Authenticate and retrieve a profile

```bash
curl -i -u Emily.Smith http://localhost:8080/api/auth/login
curl -i -u Emily.Smith http://localhost:8080/api/trainees/Emily.Smith
curl -i -u Daniel.Smith http://localhost:8080/api/training-types
```

### Request body reference

The following JSON examples are illustrative; use actual profile names and credentials. Optional trainee address and birth date may be omitted at registration. Do not use the example password in a real account.

| Operation | JSON body |
|---|---|
| Change password | `{"newPassword":"<new-password>"}` |
| Update trainee | `{"firstName":"Emily","lastName":"Johnson","dateOfBirth":"2000-05-15","address":"Mazatlan","isActive":true}` |
| Update trainer | `{"firstName":"Daniel","lastName":"Johnson","isActive":true}` |
| Change status | `{"isActive":false}` |
| Replace assignments | `{"trainers":[{"username":"Daniel.Smith"}]}` |
| Clear assignments | `{"trainers":[]}` |
| Add training | `{"traineeUsername":"Emily.Smith","trainerUsername":"Daniel.Smith","trainingName":"Morning Cardio","trainingDate":"2026-12-15","trainingDuration":60}` |

### Assign trainers and add a training

```bash
curl -i -u Emily.Smith -X PUT http://localhost:8080/api/trainees/Emily.Smith/trainers \
  -H 'Content-Type: application/json' \
  -d '{"trainers":[{"username":"Daniel.Smith"}]}'

curl -i -u Daniel.Smith -X POST http://localhost:8080/api/trainings \
  -H 'Content-Type: application/json' \
  -d '{"traineeUsername":"Emily.Smith","trainerUsername":"Daniel.Smith","trainingName":"Morning Cardio","trainingDate":"2026-12-15","trainingDuration":60}'
```

### Search trainings

```bash
curl -i -u Emily.Smith --get http://localhost:8080/api/trainees/Emily.Smith/trainings \
  --data-urlencode 'fromDate=2026-12-01' \
  --data-urlencode 'toDate=2026-12-31' \
  --data-urlencode 'trainerName=Daniel' \
  --data-urlencode 'trainingTypeId=1'

curl -i -u Daniel.Smith --get http://localhost:8080/api/trainers/Daniel.Smith/trainings \
  --data-urlencode 'traineeName=Emily'
```

All search filters are optional. Dates use ISO `YYYY-MM-DD`; training duration in responses is in minutes. Results are ordered by training date and ID descending.

### Error handling

| HTTP status | Meaning |
|---|---|
| 400 | Invalid input, malformed JSON or invalid filters |
| 401 | Missing or invalid credentials, or inactive profile during regular authentication; includes `WWW-Authenticate` |
| 403 | Role or ownership violation |
| 404 | Required resource not found |
| 405 | HTTP method not supported |
| 409 | Requested status conflicts with the current state after successful authentication |
| 500 | Unexpected server error |

Errors use `application/problem+json`. A validation failure may include an `errors` map from field names to lists of messages. Example:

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

## OpenAPI and Swagger UI

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Springdoc generates the contract from controllers, DTO annotations and Spring MVC mappings. `OpenApiConfig` configures metadata and Basic authentication; `OpenApiDocumentationConfig` registers reusable error responses, the problem schema and transaction header. The Springdoc Web MVC UI starter supplies the generated documentation and bundled Swagger UI. No manually registered web context or custom server is needed.

Use **Authorize** to enter local test credentials for protected operations. Registration does not require authorization. Avoid exposing passwords or Authorization headers in screenshots.

```bash
# Optional: jq is required for this command.
curl -fsS http://localhost:8080/v3/api-docs | jq '[.paths[] | to_entries[] | select(.key | IN("get","post","put","patch","delete"))] | length'
```

Expected operation count: **17**. Export the live specification for delivery evidence if needed.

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
| `DatabaseSchemaHealthIndicator` | Checks required tables in the configured public schema |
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
| Credentials and security | `AuthenticationServiceTest`, `AuthenticationGuardTest`, `UserCredentialsServiceTest`, `BCryptPasswordEncoderAdapterTest`, `SensitiveDtoTest` |
| Persistence | `JpaTrainerDaoIntegrationTest`, `JpaTraineeDaoIntegrationTest`, `JpaTrainingDaoIntegrationTest`, `JpaUserDaoIntegrationTest` |
| End-to-end Java use cases | `GymFacadeIntegrationTest` |
| Configuration and catalog | `ConfigIntegrationTest` |
| REST registration and authentication | `RestRegistrationAuthenticationIntegrationTest` |
| REST profiles, assignments and trainings | MockMvc integration scenarios |
| HTTP logging and API documentation | Transaction tracing, credential redaction and OpenAPI contract checks |
| Application lifecycle | `MainTest` |
| Actuator | `ActuatorIntegrationTest` and custom health indicator tests |
| Custom metrics | `MicrometerRegistrationMetricsTest`, `GymGaugeMetricsTest`, `MicrometerTrainingMetricsTest`, `MetricsIntegrationTest` |
| Authentication coverage | `AuthenticationCoverageIntegrationTest`: two public endpoints, 15 protected endpoints checked for missing and incorrect credentials |

Coverage includes invalid credentials, inactive profile authentication restrictions, secure self-reactivation, role and ownership checks, username collisions, password updates, activation/deactivation, cascade deletion, dynamic search criteria, many-to-many assignments, duration conversion and catalog initialization.

Additional regression tests verify that inactive users cannot access protected resources, change passwords or reactivate their profiles through regular profile updates. Self-reactivation is tested for valid credentials, invalid credentials, incorrect roles and ownership violations.

Authentication regression tests retain coverage of password changes, inactive profiles, role restrictions and self-reactivation. The new metrics tests also cover commit and rollback behavior.

### Run tests

```bash
# Compile production and test code
mvn clean test-compile

# Unit tests only
mvn -Dtest='*Test,!*IntegrationTest,!ConfigTest' test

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

The following measurements were recorded in the prior REST module after implementing active profile restrictions and secure self-reactivation. They are historical and are **not** the coverage of the current Spring Boot branch. Run `mvn clean verify` to obtain the current results.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 6,266 / 6,443 | 97.25% |
| Lines | 1,423 / 1,474 | **96.54%** |
| Branches | 306 / 332 | 92.17% |
| Methods | 392 / 416 | 94.23% |
| Classes | 106 / 107 | 99.07% |

### Spring Boot results — December 22, 2026

The latest supplied JaCoCo report for the Spring Boot migration records the following totals. Percentages are calculated from the covered and total counts.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 6,338 / 6,488 | 97.69% |
| Lines | 1,370 / 1,414 | **96.89%** |
| Branches | 328 / 355 | 92.39% |
| Methods | 403 / 422 | 95.50% |
| Classes | 109 / 110 | 99.09% |

The application and web security packages, configuration and custom health indicators each report 100% instruction and branch coverage. The application service package reports 98% instruction coverage and 100% branch coverage, as displayed by JaCoCo.

### Coverage evolution

| Metric | Hibernate release | REST v3.0.0 (December 15, 2026) | Authentication fix (December 20, 2026) | Spring Boot (December 22, 2026) |
|---|---:|---:|---:|---:|
| Line coverage | 96.53% | 96.51% | 96.54% | 96.89% |
| Branch coverage | 93.33% | 91.98% | 92.17% | 92.39% |

The authentication fix introduces additional unit and integration tests for inactive profiles, password change restrictions, secure self-reactivation and authorization checks.

The REST module adds a substantially larger HTTP and infrastructure surface. Coverage includes generated mapper code where reported by JaCoCo. 

Test counts and pass/fail totals must be verified using the corresponding Surefire reports. Coverage is an indicator of exercised code, not proof of correctness or absence of security defects.

### Spring Boot delivery verification

Before publishing the final feature branch:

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

Passwords, hashes and initial credentials must not be written to logs. Avoid enabling SQL parameter binding traces in environments containing real user data. SQL statement logging can be useful locally but should be disabled or reduced in deployed environments.

## Troubleshooting

| Symptom | Check |
|---|---|
| Connection refused | Start the native PostgreSQL service or check `docker compose ps`; verify host and port. |
| Password authentication failed | Check role credentials against the existing PostgreSQL instance; changing `.env` alone does not change database passwords. |
| Database does not exist | Provision the database for the selected profile. |
| Schema validation failed | Check DDL mode and existing schema; use `update` only for local development or apply explicit migrations. |
| Training type not found | Verify `spring.sql.init.mode` / `DB_INIT_MODE`, the seed SQL, and catalog rows. |
| Tests refuse to start | Verify the active test profile, `.env.test`, `DB_NAME=gym_system_test`, and the actual PostgreSQL target. |
| No JaCoCo report | Run `mvn clean verify` and check JaCoCo configuration in `pom.xml`. |
| HTTP connection refused | Run `mvn spring-boot:run`, confirm `SERVER_PORT` and check Tomcat startup logs. |
| Swagger UI or specification unavailable | Confirm the running build, Springdoc starter, and `/v3/api-docs`. |
| Duplicate SQL messages | Set `HIBERNATE_SHOW_SQL=false` when using the `org.hibernate.SQL` logger. |
| UnknownHostException: `${DB_HOST}` | Supply database environment variables for dev, stg and prod in the same terminal. |
| Management endpoint unreachable | Ensure the application is running, use `127.0.0.1:8081`, and check `MANAGEMENT_PORT`. |
