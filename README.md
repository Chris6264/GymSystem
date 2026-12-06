# Gym System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Framework](https://img.shields.io/badge/Spring%20Framework-7.1.0-6DB33F)
![Hibernate](https://img.shields.io/badge/Hibernate-7.4.17.Final-59666C)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)
![Build](https://img.shields.io/badge/Build-Maven-C71A36)
![Tests](https://img.shields.io/badge/Tests-passing-brightgreen)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-96.53%25-brightgreen)

A Spring-based Gym CRM system developed as part of the **EPAM Java Specialization Program — Hibernate module**. It manages trainer profiles, trainee profiles, training sessions and trainer assignments using PostgreSQL, Hibernate ORM and a hexagonal architecture.

This module evolves the previous Spring Core implementation from in-memory storage to relational persistence, adding authentication, BCrypt password hashing, dynamic queries, transaction management and database integration tests. It uses Java-based Spring configuration without Spring Boot or XML bean definitions.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Database model](#database-model)
- [Authentication and business rules](#authentication-and-business-rules)
- [Application API](#application-api)
- [Testing and code coverage](#testing-and-code-coverage)
- [Logging](#logging)
- [Troubleshooting](#troubleshooting)
- [Scope and limitations](#scope-and-limitations)

## Features

| # | Functional requirement | Application entry point (`GymFacade`) |
|---:|---|---|
| 1 | Create trainer profile | `createTrainer` |
| 2 | Create trainee profile | `createTrainee` |
| 3 | Authenticate trainee | `authenticateTrainee` |
| 4 | Authenticate trainer | `authenticateTrainer` |
| 5 | Select trainer profile by username | `selectTrainer` |
| 6 | Select trainee profile by username | `selectTrainee` |
| 7 | Change trainee password | `changeTraineePassword` |
| 8 | Change trainer password | `changeTrainerPassword` |
| 9 | Update trainer profile | `updateTrainer` |
| 10 | Update trainee profile | `updateTrainee` |
| 11 | Activate/deactivate trainee | `activateTrainee`, `deactivateTrainee` |
| 12 | Activate/deactivate trainer | `activateTrainer`, `deactivateTrainer` |
| 13 | Delete trainee profile | `deleteTrainee` |
| 14 | Query trainee trainings by criteria | `getTraineeTrainings` |
| 15 | Query trainer trainings by criteria | `getTrainerTrainings` |
| 16 | Add training | `createTraining` |
| 17 | List trainers not assigned to a trainee | `getUnassignedTrainers` |
| 18 | Update trainee's trainer list | `updateTraineeTrainers` |

An additional authenticated and ownership-restricted `selectTraining` operation retrieves a training by ID.

## Architecture

The project follows **Hexagonal Architecture (Ports and Adapters)**. Domain models are independent of JPA, and persistence adapters translate between domain objects and database entities.

```mermaid
flowchart TD
    Main[Main] --> Context[Spring ApplicationContext]
    Context -. wires .-> Facade[GymFacade]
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
| Infrastructure | JPA entities, DAO adapters, mappers, converters, BCrypt and Spring configuration |

Design principles include dependency inversion, dependency injection, Facade, DAO, separation of concerns, SOLID, KISS and DRY. Hibernate dirty checking manages changes to managed entities; JPQL handles fixed queries and the JPA Criteria API builds dynamic training searches.

## Technology stack

| Technology | Purpose |
|---|---|
| Java 21 | Language and runtime |
| Spring Framework 7.1.0 | IoC, DI, ORM, JDBC and transactions |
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

Versions reflect the recorded Hibernate run; `pom.xml` is authoritative for dependency versions.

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
    │   │       └── security/
    │   └── resources/
    │       ├── db/seed/training_types.sql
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

Use the branch containing the Hibernate module (`feature/hibernate` during development, or `main` once merged).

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
DB_USER=gym_app
DB_PASSWORD=replace_with_local_password
HIBERNATE_DDL_AUTO=update
HIBERNATE_SHOW_SQL=true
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

The Java application runs on the host and connects to PostgreSQL through the published port, normally `localhost:5432`. Docker provides the database infrastructure, not an HTTP application server.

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

The current module initializes the Spring context, creates or validates the schema, initializes the catalog, and closes the context. A successful exit is expected: it is not yet a REST API or a continuously running web server.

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

The previous module's automatic JSON demo-data loading is not required in the Hibernate module. Profiles and trainings are created through application use cases or test fixtures.

## Authentication and business rules

- Profile creation is the only business operation that does not require existing credentials.
- Usernames use `FirstName.LastName`, with numerical suffixes for collisions. The database enforces global uniqueness.
- Initial passwords contain 10 randomly generated characters using `SecureRandom`. Only BCrypt hashes are stored; the initial password is returned in `ProfileCreationResult` for delivery to the user.
- `AuthenticationRequest` carries username and password. `AuthenticationGuard` enforces role-specific access. Training selection additionally checks ownership and returns an empty `Optional` for unrelated or missing trainings.
- Password changes verify the current password, reject invalid or unchanged passwords, and persist the new hash in a write transaction. BCrypt input is limited to 72 UTF-8 bytes; the application requires at least 10 characters for a new password.
- Profile updates preserve existing IDs, password hash and active status; name changes may regenerate the username. Status changes are separate and non-idempotent.
- Inactive profiles can authenticate under the current policy so they can reactivate themselves. Active status is not a general access restriction in this module.
- Training creation is restricted to the authenticated trainer and validates trainee existence, training type, date and positive whole-second duration.
- Training searches are scoped to the authenticated profile, with optional inclusive date bounds, case-insensitive partial participant names, and a training type filter for trainees.
- Assignment updates replace the complete trainer set; an empty set clears assignments. All requested trainers must exist before changes are made. Transactions and a pessimistic lock on the trainee coordinate assignment updates.
- Profile results redact password hashes. Credential DTOs exclude sensitive fields from their string representations.

## Application API

`GymFacade` is the public Java entry point. The current module does not expose HTTP endpoints. The following examples assume an initialized Spring context and existing test/demo profiles; placeholders are not real credentials.

```java
GymFacade gym = context.getBean(GymFacade.class);

AuthenticationRequest trainer = new AuthenticationRequest(
        "David.Wilson", "<trainer-password>");
AuthenticationRequest trainee = new AuthenticationRequest(
        "John.Smith", "<trainee-password>");

boolean authenticated = gym.authenticateTrainer(
        trainer.username(), trainer.password());

var profile = gym.selectTrainee(trainee);
```

### Add and search trainings

```java
var training = gym.createTraining(trainer,
        new TrainingCreationRequest(
                trainee.username(), "Morning Cardio", 1L,
                LocalDate.of(2026, 12, 1), Duration.ofHours(1)));

var traineeTrainings = gym.getTraineeTrainings(trainee,
        new TraineeTrainingCriteria(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31), "David", 1L));

var trainerTrainings = gym.getTrainerTrainings(trainer,
        new TrainerTrainingCriteria(null, null, "John"));

var selected = gym.selectTraining(trainee, training.getTrainingId());
```

### Trainer assignments

```java
var available = gym.getUnassignedTrainers(trainee);

var assigned = gym.updateTraineeTrainers(trainee,
        new TrainerAssignmentRequest(Set.of(trainer.username())));

// Clear all assignments (historical trainings remain intact).
gym.updateTraineeTrainers(trainee,
        new TrainerAssignmentRequest(Set.of()));
```

These snippets use application DTOs, `java.time.LocalDate`, `java.time.Duration` and `java.util.Set`.

## Testing and code coverage

The suite uses JUnit Jupiter and Mockito for isolated unit tests and real Spring/Hibernate/PostgreSQL integration tests. Test fixtures create controlled data; integration tests use `.env.test`, reset database state between scenarios and run sequentially.

| Test area | Representative tests |
|---|---|
| Domain validation | `TrainingValidationServiceTest`, `PasswordValidationServiceTest` |
| Application services | `TrainerServiceTest`, `TraineeServiceTest`, `TrainingServiceTest` |
| Credentials and security | `AuthenticationServiceTest`, `AuthenticationGuardTest`, `UserCredentialsServiceTest`, `BCryptPasswordEncoderAdapterTest`, `SensitiveDtoTest` |
| Persistence | `JpaTrainerDaoIntegrationTest`, `JpaTraineeDaoIntegrationTest`, `JpaTrainingDaoIntegrationTest`, `JpaUserDaoIntegrationTest` |
| End-to-end Java use cases | `GymFacadeIntegrationTest` |
| Configuration and catalog | `ConfigTest` |

Coverage includes invalid credentials, role and ownership checks, username collisions, password updates, activation/deactivation, cascade deletion, dynamic search criteria, many-to-many assignments, duration conversion and catalog initialization.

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

### Recorded results — December 6, 2026

All tests passed in the reported local run. The following measurements come from the corresponding JaCoCo report. Exact test execution counts should be taken from Surefire rather than inferred from coverage.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 3,245 / 3,356 | 96.69% |
| Lines | 807 / 836 | **96.53%** |
| Branches | 168 / 180 | 93.33% |
| Methods | 227 / 246 | 92.28% |
| Classes | 49 / 50 | 98.00% |

| Package | Instruction coverage | Branch coverage |
|---|---:|---:|
| Application services | 96% | 89% |
| Domain services | 92% | 100% |
| JPA DAO adapters | 98% | 97% |
| Application security | 93% | 90% |
| Infrastructure configuration | 97% | 50% |
| JPA entities | 94% | 50% |
| Facade | 100% | N/A |
| Duration converter | 100% | 100% |
| Infrastructure security | 100% | N/A |

Package-level percentages are the rounded display values from JaCoCo. Coverage is a useful indicator of exercised code, not proof of correctness or absence of security defects.

## Logging

SLF4J and Logback provide parameterized logging, configured in `src/main/resources/logback.xml`.

| Level | Purpose |
|---|---|
| DEBUG | Service requests, DAO operations and authentication outcomes |
| INFO | Application lifecycle and infrastructure initialization |
| WARN | Rejected access and relevant abnormal conditions |
| ERROR | Startup, configuration and persistence failures |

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
| Application exits with code 0 | Expected for the current non-web module; the Spring context closes after startup. |

