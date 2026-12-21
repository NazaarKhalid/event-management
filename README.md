# Event Registration System

A small Java/Maven event registration system built for the SE423 lab final.

## Modules

| Package | Responsibility |
|---|---|
| `com.eventreg.model` | Immutable data: participants, requests, records, status |
| `com.eventreg.session` | Session management and seat capacity |
| `com.eventreg.records` | Storage of confirmed registration records |
| `com.eventreg.registration` | Participant registration, queue, async processing |

Each package has one job (high cohesion). `RegistrationService` receives the
session manager and the repository through its constructor rather than creating
them, so the modules can be swapped or tested in isolation (low coupling).

## Build and run

```bash
mvn clean compile
mvn test
mvn clean package
java -cp target/classes com.eventreg.App
```

## Concurrency features

| Requirement | Where |
|---|---|
| Thread pool / ExecutorService | `App` demos 1 and 3 |
| CompletableFuture | `AsyncRegistrationProcessor` |
| Producer-consumer | `RegistrationQueue` (bounded `BlockingQueue`) |
| Semaphore for capacity | `Session.reserveSeat()` |

## Tests

```bash
mvn test
```

- `SessionTest` - capacity boundaries
- `RegistrationServiceTest` - valid, duplicate, full, invalid input
- `RegistrationRepositoryTest` - one record per participant per session
- `ConcurrentRegistrationTest` - capacity and duplicate rules hold under load
