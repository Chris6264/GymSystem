# Gym System

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Framework](https://img.shields.io/badge/Spring%20Framework-7.1.0-6DB33F)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)
![Tests](https://img.shields.io/badge/Tests-119%20passed-brightgreen)
![Line Coverage](https://img.shields.io/badge/Line%20Coverage-94.36%25-brightgreen)

A Spring-based Gym CRM system developed as part of the **EPAM Java Specialization Program — Spring Core**. The application manages trainer profiles, trainee profiles, and training sessions using in-memory storage, automatic credential generation, and a hexagonal architecture.

The project demonstrates dependency injection, inversion of control, bean lifecycle management, clean code principles, logging, and automated testing without relying on Spring Boot or an external database.

## Features

| Operation | Trainer | Trainee | Training |
|---|:---:|:---:|:---:|
| Create | Yes | Yes | Yes |
| Update | Yes | Yes | — |
| Delete | — | Yes | — |
| Select by ID | Yes | Yes | Yes |

- Independent in-memory storage for each entity type.
- Automatic initialization from a JSON file during application startup.
- Unique username generation across trainer and trainee profiles.
- Random 10-character password generation using `SecureRandom`.
- Input validation and exception handling.
- Structured application logging with SLF4J and Logback.
- Automated unit tests and code coverage reporting with JaCoCo.

## Architecture

The application follows **Hexagonal Architecture (Ports and Adapters)**, separating domain logic, application use cases, and infrastructure concerns.

```mermaid
flowchart TD
    Main[Application entry point] --> Context[Spring ApplicationContext]
    Context -. initializes .-> Facade[GymFacade]
    Facade --> Input[Input ports / Use cases]
    Input --> Services[Application services]
    Services --> Domain[Domain models and validators]
    Services --> Credentials[UserCredentialsService]
    Services --> Output[Output ports / DAO interfaces]
    Credentials --> Domain
    Credentials --> Output
    Output --> DAO[In-memory DAO adapters]
    DAO --> Storage[Spring-managed HashMap beans]
    BPP[StorageBeanPostProcessor] --> Storage
    JSON[(initial_data.json)] --> BPP
```

### Architectural layers

| Layer | Responsibility |
|---|---|
| Domain | Models, business validation, and credential generation logic. |
| Application | Use cases, service orchestration, input and output ports, and the application facade. |
| Infrastructure | DAO implementations, Spring configuration, and JSON-based storage initialization. |

### Design patterns and principles

- **Facade:** `GymFacade` provides a unified entry point for application operations.
- **DAO:** Persistence operations are encapsulated behind dedicated interfaces.
- **Dependency Injection:** Spring manages object construction and dependency wiring.
- **Ports and Adapters:** Application services depend on abstractions instead of concrete persistence implementations.
- **SOLID, KISS, and DRY:** Responsibilities are separated, reusable logic is centralized, and unnecessary complexity is avoided.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Framework 7.1.0 | IoC container, dependency injection, and bean lifecycle management |
| Maven | Build and dependency management |
| Jackson | JSON deserialization and Java Time support |
| Lombok | Reduction of boilerplate code |
| SLF4J and Logback | Application logging |
| JUnit Jupiter | Automated testing |
| Mockito | Mocking and interaction verification |
| JaCoCo | Code coverage analysis |

## Project Structure

```text
gym-system/
├── data/
│   └── initial_data.json
├── src/
│   ├── main/
│   │   ├── java/com/epam/training/
│   │   │   ├── Main.java
│   │   │   ├── application/
│   │   │   │   ├── facade/
│   │   │   │   ├── port/
│   │   │   │   │   ├── in/
│   │   │   │   │   └── out/
│   │   │   │   └── service/
│   │   │   ├── domain/
│   │   │   │   ├── model/
│   │   │   │   └── service/
│   │   │   └── infrastructure/
│   │   │       ├── config/
│   │   │       └── persistance/
│   │   │           ├── dao/
│   │   │           └── storage/
│   │   └── resources/
│   │       ├── application.properties
│   │       └── logback.xml
│   └── test/
│       └── java/com/epam/training/
│           ├── application/
│           ├── domain/
│           ├── infrastructure/
│           └── support/
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

- JDK 21
- Apache Maven
- Git (optional, for cloning the repository)

Verify your environment:

```bash
java -version
mvn -version
```

### Build and run

From the project root, execute:

```bash
mvn clean verify
```

To launch the application, open the Maven project in your IDE and run `com.epam.training.Main`. Set the working directory to the project root so the relative JSON path resolves correctly.

Alternatively, run from Maven using the Exec plugin:

```bash
mvn compile exec:java -Dexec.mainClass=com.epam.training.Main
```

The current Spring Core module initializes the application context, loads the storage beans, and closes the context automatically. It does not expose a REST API or an interactive user interface.

## Configuration and Storage

The storage location is configured in `src/main/resources/application.properties`:

```properties
storage.file.path=data/initial_data.json
```

The JSON data file is external to the compiled application. The properties file is loaded from the classpath using `@PropertySource`.

Each entity has a dedicated Spring-managed storage bean:

| Bean | Storage type |
|---|---|
| `trainerStorage` | `Map<Long, Trainer>` |
| `traineeStorage` | `Map<Long, Trainee>` |
| `trainingStorage` | `Map<Long, Training>` |

`StorageBeanPostProcessor` reads the configured file, deserializes the corresponding JSON namespaces, and populates the maps during bean initialization. The supplied seed data contains three trainers, four trainees, and four training sessions.

Spring configuration is annotation-based. Services are injected into `GymFacade` through its constructor, while services and DAO dependencies use setter injection.

The storage is volatile: changes made during execution are not persisted to the JSON file.

## Credential Generation

Usernames are generated by concatenating the user's first and last names with a dot. When a username is already registered in either the trainer or trainee storage, a numerical suffix is appended until an available username is found.

| Profile | Generated username |
|---|---|
| Existing trainer | `John.Smith` |
| New trainer | `John.Smith1` |
| New trainee | `John.Smith2` |
| Another trainer | `John.Smith3` |

Passwords are generated using `SecureRandom` and contain 10 characters. During profile updates, the existing password is preserved, and the username is regenerated when the user's name changes.

This credential mechanism is intended for the educational, sequential in-memory module. A production implementation would require password hashing and atomic uniqueness enforcement.

## Logging

Logging is configured through `src/main/resources/logback.xml` using SLF4J and Logback.

| Level | Usage |
|---|---|
| DEBUG | Queries, internal credential processing, and storage initialization details. |
| INFO | Successful operations and application lifecycle events. |
| WARN | Duplicate identifiers and operations involving missing entities. |
| ERROR | Storage initialization and JSON processing failures. |

Parameterized logging is used throughout the application. Passwords and complete user objects are not intentionally included in application log messages.

Example startup output (abbreviated):

```text
INFO  - Starting Gym System
INFO  - Storage initialized successfully. Namespace: trainers, records: 3
INFO  - Storage initialized successfully. Namespace: trainees, records: 4
INFO  - Storage initialized successfully. Namespace: trainings, records: 4
INFO  - Gym System initialized successfully
INFO  - Gym System finished
```

## Testing and Code Coverage

The test suite uses JUnit Jupiter and Mockito to verify application services, domain validation, credential generation, DAO operations, facade delegation, storage initialization, and Spring configuration.

Tests are designed around the Arrange–Act–Assert pattern and the FIRST principles: Fast, Independent, Repeatable, Self-validating, and Timely. Dependencies are mocked where appropriate, while persistence adapters are tested with real in-memory maps and storage initialization uses controlled test files.

### Run tests

```bash
mvn clean test
```

### Generate the coverage report

```bash
mvn clean verify
```

Open `target/site/jacoco/index.html` in your browser. On macOS:

```bash
open target/site/jacoco/index.html
```

### Test results

The recorded test suite completed with **119 passing tests**. The final JaCoCo report exceeds the required minimum line coverage of 80%.

| Metric | Covered / Total | Coverage |
|---|---:|---:|
| Instructions | 1,036 / 1,089 | 95.13% |
| Lines | 251 / 266 | **94.36%** |
| Branches | 58 / 64 | 90.63% |
| Methods | 88 / 98 | 89.80% |
| Classes | 23 / 24 | 95.83% |

Application services, facade, DAO adapters, storage initialization, and configuration achieved 100% instruction coverage in the final report. Coverage figures are based on the recorded JaCoCo report and may change as the project evolves.