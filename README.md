# Gym System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Framework](https://img.shields.io/badge/Spring%20Framework-7.1.0-6DB33F)
![Hibernate](https://img.shields.io/badge/Hibernate-7.4.17.Final-59666C)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)
![Build](https://img.shields.io/badge/Build-Maven-C71A36)
![Release](https://img.shields.io/badge/Release-v3.0.0-blue)
![API](https://img.shields.io/badge/REST-17%20endpoints-blue)
![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-96.54%25-brightgreen)
![Branch Coverage](https://img.shields.io/badge/Branch%20Coverage-92.17%25-brightgreen)

A Gym CRM REST API developed as part of the **EPAM Java Specialization Program — REST module**. It manages trainer and trainee profiles, training sessions and trainer assignments using Spring MVC, embedded Apache Tomcat, PostgreSQL and Hibernate ORM.

Version 3.0.0 extends the Spring Core and Hibernate modules with 17 HTTP operations, Basic authentication, role and ownership enforcement, request validation, standardized errors, transaction-correlated logging and automatically generated OpenAPI documentation. The project follows hexagonal architecture and uses Java-based Spring configuration without a Spring Boot application or XML bean definitions.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Database model](#database-model)
- [Authentication and business rules](#authentication-and-business-rules)
- [REST API](#rest-api)
- [OpenAPI and Swagger UI](#openapi-and-swagger-ui)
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
    Controllers --> Facade[GymFacade]
    Controllers --> WebMapper[Web DTO mappers]
    Main[Main] --> Context[Spring ApplicationContext]
    Context -. wires .-> MVC
    Context -. wires .-> Facade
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
    JPA --> Pool[HikariCP / JDBC]
    Pool --> DB[(PostgreSQL)]
    Config[Java-based Spring configuration] -. configures .-> JPA
    Seed[SQL catalog initializer] --> DB
```

| Layer | Responsibility |
|---|---|
| Domain | Business models, validation and credential generation rules |
| Application | Use cases, DTOs, authentication, authorization, orchestration and output ports |
| Infrastructure | REST controllers, DTOs, argument resolvers, logging, OpenAPI, JPA entities, DAO adapters, mappers, converters, BCrypt and Spring configuration |

Design principles include dependency inversion, dependency injection, Facade, DAO, separation of concerns, SOLID, KISS and DRY. Hibernate dirty checking manages changes to managed entities; JPQL handles fixed queries and the JPA Criteria API builds dynamic training searches.

## Technology stack

| Technology | Purpose |
|---|---|
| Java 21 | Language and runtime |
| Spring Framework 7.1.0 | IoC, DI, MVC, ORM, JDBC and transactions |
| Embedded Apache Tomcat | HTTP server and servlet container |
| Jakarta Bean Validation | Request validation |
| Jackson | JSON serialization and deserialization |
| MapStruct | Compile-time web DTO mapping |
| Springdoc OpenAPI / Swagger UI | Generated API contract and interactive documentation |
| Spring MockMvc | REST integration testing |
| Hibernate ORM 7.4.17.Final | Object-relational mapping |
| Jakarta Persistence 3.2 | Persistence API |
| PostgreSQL 17 | Relational database |
| PostgreSQL JDBC 42.7.15 | Database driver |
| HikariCP | Connection pooling |
| Docker Compose | Local database infrastructure |
| dotenv-java | External environment configuration |
| Spring Security Crypto | BCrypt password hashing |
| Lombok | Boilerplate reduction |
| SLF4J / Logback | Structured application logging |
| Maven | Dependency management and build |
| JUnit Jupiter / Mockito | Unit and integration tests |
| JaCoCo | Coverage analysis |

Versioned dependencies are based on the project configuration recorded during development; `pom.xml` is authoritative for dependency versions.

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
    │   │       └── web/
    │   │           ├── advice/
    │   │           ├── controller/
    │   │           ├── dto/request/
    │   │           ├── dto/response/
    │   │           ├── exception/
    │   │           ├── filter/
    │   │           ├── mapper/
    │   │           ├── security/
    │   │           └── server/
    │   └── resources/
    │       ├── db/seed/training_types.sql
    │       ├── swagger-ui/
    │       └── logback.xml
    └── test/
        ├── java/com/epam/training/
        │   ├── application/
        │   ├── domain/
        │   ├── infrastructure/
        │   └── support/
        └── resources/junit-platform.properties
```

## Getting started

### Prerequisites

- JDK 21
- Apache Maven
- Docker Engine or Docker Desktop with Compose v2
- Git

```bash
java -version
mvn -version
docker --version
docker compose version
```

### 1. Clone the repository

```bash
git clone https://github.com/Chris6264/GymSystem.git
cd GymSystem
```

Use `feature/rest` during development or `main` after integration. For the final release snapshot, check out `v3.0.0` once the tag has been published.

### 2. Configure the environment

Create `.env` and `.env.test` in the project root. If sanitized example files are available, copy them first:

```bash
cp .env.example .env
cp .env.test.example .env.test
```

The following is an **illustrative configuration**. Match connection variable names to `DataSourceConfig`, Hibernate settings to `JpaConfig`, and the catalog flag to `DatabaseInitializerConfig`. Replace placeholders with local credentials; never commit real passwords.

Development `.env`:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=gym_system
SERVER_PORT=8080
DB_USER=gym_app
DB_PASSWORD=replace_with_local_password
HIBERNATE_DDL_AUTO=update
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=true
DB_INITIALIZE=true
```

Test `.env.test`:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=gym_system_test
DB_USER=gym_test
DB_PASSWORD=replace_with_test_password
HIBERNATE_DDL_AUTO=create-drop
HIBERNATE_SHOW_SQL=false
HIBERNATE_FORMAT_SQL=false
DB_INITIALIZE=true
```

| Setting | Purpose |
|---|---|
| `SERVER_PORT` | Embedded HTTP server port (default 8080) |
| `DB_HOST`, `DB_PORT` | PostgreSQL host and published port |
| `DB_NAME` | Target database; `gym_system_test` is required for integration tests |
| `DB_USER`, `DB_PASSWORD` | Illustrative connection credential keys; check actual config |
| `HIBERNATE_DDL_AUTO` | Schema management strategy |
| `HIBERNATE_SHOW_SQL`, `HIBERNATE_FORMAT_SQL` | Illustrative SQL logging keys; check actual config |
| `DB_INITIALIZE` | Enables the SQL catalog initializer; use `DB_INITIALIZE_CATALOG` instead if the flag was renamed in code |

`update` is convenient for local development; `validate` checks an existing schema without modifying it. `create-drop` is exclusively for disposable tests. For deployment, prefer explicit, versioned migrations and `validate`.

Ensure local secrets are ignored by Git:

```gitignore
.env
.env.test
```

Track sanitized `.env.example` and `.env.test.example` templates only. Verify with `git check-ignore .env .env.test` and `git ls-files -- .env .env.test` (the latter should return no paths). System environment variables may override dotenv values; verify them before running tests.

### 3. Start PostgreSQL using Docker Compose

From the project root, using the repository's Compose configuration:

```bash
docker compose config --services
docker compose up -d
docker compose ps
docker compose logs --tail=50
```

The Java application runs on the host and connects to PostgreSQL through the published port, normally `localhost:5432`. Docker provides the database infrastructure; the Java process hosts the HTTP server.

If preparing a new local Compose file, the following is a **reference example**, not a required replacement for the repository's configuration:

```yaml
services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: ${DB_NAME:-gym_system}
      POSTGRES_USER: ${DB_USER:?Set DB_USER in .env}
      POSTGRES_PASSWORD: ${DB_PASSWORD:?Set DB_PASSWORD in .env}
    ports:
      - "127.0.0.1:${DB_PORT:-5432}:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $$POSTGRES_USER -d $$POSTGRES_DB"]
      interval: 5s
      timeout: 5s
      retries: 10
volumes:
  postgres_data:
```

The official image applies its initial database/user settings only when initializing an empty data directory. Changing `.env` does not recreate databases or reset existing passwords. Keep the named volume to preserve development data.

### 4. Prepare the separate test database

If the Compose setup does not already provision `gym_system_test`, create it with an administrative PostgreSQL account. For the reference Compose service above, open `psql` as the configured initial PostgreSQL user (replace service and role names for the actual setup):

```bash
docker compose exec postgres psql -U gym_app -d postgres
```

In `psql`, if the role and database do not already exist:

```sql
CREATE ROLE gym_test LOGIN;
```

```text
\password gym_test
```

```sql
CREATE DATABASE gym_system_test OWNER gym_test;
```

```text
\q
```

Use the password set interactively in `.env.test`. Prefer a dedicated non-superuser for tests, with ownership of the disposable test database and no access to development data. In PostgreSQL, databases may grant `CONNECT` to `PUBLIC` by default; restrict grants as appropriate for stronger isolation. The reference image's initial role is an administrator; use a separate least-privilege application role for non-local deployments.

**Warning:** integration tests perform schema creation/deletion and truncate data. Never use a valuable or shared database for `gym_system_test`. Test configuration verifies both the configured database name and the actual connection before destructive operations.

### 5. Compile and run

```bash
mvn clean compile
```

Run `com.epam.training.Main` from the IDE with the project root as its working directory, or use Maven:

```bash
mvn compile exec:java -Dexec.mainClass=com.epam.training.Main
```

The application initializes Spring, Hibernate and the training type catalog, starts embedded Tomcat and waits for HTTP requests. Keep it running while using the API. Stop it with Ctrl+C or the IDE stop control; the lifecycle code closes the server and Spring context.

Default URLs: `http://localhost:8080/swagger-ui/index.html` and `http://localhost:8080/v3/api-docs`. Use HTTPS or a TLS-terminating proxy outside trusted local development environments.

### 6. Stop the database

```bash
docker compose stop
# Or remove containers and networks while retaining named volumes:
docker compose down
```

Do not use `docker compose down -v` unless intentionally deleting the database volume and all of its data.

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

`DatabaseInitializerConfig` registers Spring's `DataSourceInitializer` and depends on `entityManagerFactory`, ensuring schema initialization precedes execution of `db/seed/training_types.sql`. The SQL script populates the fixed catalog idempotently. There is no public CRUD API for training types.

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

Springdoc generates the contract from controllers, DTO annotations and Spring MVC mappings. `OpenApiConfig` configures metadata and Basic authentication; `OpenApiDocumentationConfig` registers reusable error responses, the problem schema and transaction header. The UI is served using Swagger UI web assets without converting the application to Spring Boot.

Use **Authorize** to enter local test credentials for protected operations. Registration does not require authorization. Avoid exposing passwords or Authorization headers in screenshots.

```bash
# Optional: jq is required for this command.
curl -fsS http://localhost:8080/v3/api-docs | jq '[.paths[] | to_entries[] | select(.key | IN("get","post","put","patch","delete"))] | length'
```

Expected operation count: **17**. Export the live specification for delivery evidence if needed.

## Testing and code coverage

The suite uses JUnit Jupiter and Mockito for isolated unit tests, Spring MockMvc for HTTP scenarios and real Spring/Hibernate/PostgreSQL integration tests. Test fixtures create controlled data; integration tests use `.env.test`, reset database state between scenarios and run sequentially.

| Test area | Representative tests |
|---|---|
| Domain validation | `TrainingValidationServiceTest`, `PasswordValidationServiceTest` |
| Application services | `TrainerServiceTest`, `TraineeServiceTest`, `TrainingServiceTest` |
| Credentials and security | `AuthenticationServiceTest`, `AuthenticationGuardTest`, `UserCredentialsServiceTest`, `BCryptPasswordEncoderAdapterTest`, `SensitiveDtoTest` |
| Persistence | `JpaTrainerDaoIntegrationTest`, `JpaTraineeDaoIntegrationTest`, `JpaTrainingDaoIntegrationTest`, `JpaUserDaoIntegrationTest` |
| End-to-end Java use cases | `GymFacadeIntegrationTest` |
| Configuration and catalog | `ConfigTest` |
| REST registration and authentication | `RestRegistrationAuthenticationIntegrationTest` |
| REST profiles, assignments and trainings | MockMvc integration scenarios |
| HTTP logging and API documentation | Transaction tracing, credential redaction and OpenAPI contract checks |
| Application lifecycle | `MainTest` (mock server, no blocking await) |

Coverage includes invalid credentials, inactive profile authentication restrictions, secure self-reactivation, role and ownership checks, username collisions, password updates, activation/deactivation, cascade deletion, dynamic search criteria, many-to-many assignments, duration conversion and catalog initialization.

Additional regression tests verify that inactive users cannot access protected resources, change passwords or reactivate their profiles through regular profile updates. Self-reactivation is tested for valid credentials, invalid credentials, incorrect roles and ownership violations.

A regression discovered during integration testing was the missing write-transaction annotation on `changeTraineePassword`. The fix ensures password changes are committed rather than silently remaining in a read-only persistence context.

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

### Recorded results — December 20, 2026

The following measurements were calculated from the local JaCoCo report after implementing active profile authentication validation and secure self-reactivation in response to mentor feedback.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 6,266 / 6,443 | 97.25% |
| Lines | 1,423 / 1,474 | **96.54%** |
| Branches | 306 / 332 | 92.17% |
| Methods | 392 / 416 | 94.23% |
| Classes | 106 / 107 | 99.07% |

### Coverage evolution

| Metric | Hibernate release | REST v3.0.0 (December 15, 2026) | Authentication fix (December 20, 2026) |
|---|---:|---:|---:|
| Line coverage | 96.53% | 96.51% | 96.54% |
| Branch coverage | 93.33% | 91.98% | 92.17% |

The authentication fix introduces additional unit and integration tests for inactive profiles, password change restrictions, secure self-reactivation and authorization checks.

The REST module adds a substantially larger HTTP and infrastructure surface. Coverage includes generated mapper code where reported by JaCoCo. The lifecycle tests exercise startup and cleanup without running a blocking real `Main.main()`.

Test counts and pass/fail totals must be verified using the corresponding Surefire reports. Coverage is an indicator of exercised code, not proof of correctness or absence of security defects.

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
| Connection refused | Start Docker and check `docker compose ps`; verify host and published port. |
| Password authentication failed | Check role credentials against the existing PostgreSQL instance; changing `.env` alone does not change database passwords. |
| Database does not exist | Provision the required development or test database. |
| Schema validation failed | Check DDL mode and existing schema; use `update` only for local development or apply explicit migrations. |
| Training type not found | Confirm catalog flag, SQL resource path and catalog rows. |
| Tests refuse to start | Verify `.env.test`, `DB_NAME=gym_system_test`, `HIBERNATE_DDL_AUTO=create-drop` and environment overrides. |
| No JaCoCo report | Run `mvn clean verify` and check JaCoCo configuration in `pom.xml`. |
| HTTP connection refused | Start `Main`, confirm `SERVER_PORT` and check Tomcat startup logs. |
| Swagger UI or specification unavailable | Confirm the running build and check `/v3/api-docs` and web resource mappings. |
| Duplicate SQL messages | Set `HIBERNATE_SHOW_SQL=false` when using the `org.hibernate.SQL` logger. |
| Tests never terminate | Do not invoke the blocking real `Main.main()` directly in a unit test. |


