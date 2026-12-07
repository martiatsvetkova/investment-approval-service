# Investment Application Approval Service

A service for submitting investment applications and approving or rejecting them. Built with Spring Boot, PostgreSQL, and a React frontend.

- An **investment application (IA)** has a title, description, amount, currency, category, cost center and a human-readable reference number (for example `IA-2026-0001`).
- The number of approvers required is `ceil(amount / 1000)`.
- An application is **approved** once it has the required number of approvals, and **rejected** on the first rejection.

## How to run locally

Prerequisites: [Docker](https://www.docker.com/) (with Docker Compose).

From the repository root:

```bash
docker compose up --build
```

This starts three services:

| Service | URL | Notes |
|---|---|---|
| frontend | http://localhost:3000 | React app, served by Nginx |
| backend | http://localhost:8080 | REST API |
| postgres | internal only | not published to the host |

Useful endpoints:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/actuator/health

### Demo accounts

All demo users share the password **`password`** (seeded by Flyway).

| Username | Roles |
|---|---|
| `alice` | REQUESTER |
| `bob` | APPROVER |
| `carol` | APPROVER |
| `dave` | APPROVER |
| `erin` | REQUESTER, APPROVER |
| `frank` | REQUESTER |
| `grace` | REQUESTER |

To try it: log in as `alice`, create an application, log in as `bob` and approve it.

## How to run the tests

Prerequisites: JDK 21 and a **running** Docker daemon (for example, Docker Desktop).
The tests use Testcontainers to start a real PostgreSQL in a Docker container, so
Docker must be available while they run.

The Docker image build intentionally skips the tests (`mvn -DskipTests` in
`backend/Dockerfile`); run them separately, as shown below.

```bash
cd backend
./mvnw test          # on Windows: .\mvnw.cmd test
```

The test suite covers the approval rules (including edge cases), validation, access control, status transitions, concurrency and the finalization event.

## Architecture

- **Modular monolith, package-by-feature**: `application`, `approval`, `catalog`, `security`, `notification`, `common`.
- **Stack**: Spring Boot 4.2, Java 21, Spring Data JPA, Spring Security, PostgreSQL, Flyway (schema and seed migrations), springdoc (OpenAPI).
- **Authentication**: stateless JWT (Spring Security OAuth2 Resource Server, RS256) issued by a JSON login endpoint, users and roles stored in PostgreSQL, BCrypt password hashing.
- **Access model (global)**: approvers see all applications; requesters see only their own.
- **Concurrency**: `PESSIMISTIC_WRITE` serializes decisions; the database also enforces one decision per approver.
- **Events**: a finalization event is published through a domain port (`FinalizationEventPublisher` → `InProcessFinalizationEventPublisher`) and handled after the transaction commits.

## Design decisions and trade-offs

- **Spring Boot 4.2 / Java 21** — kept the generated baseline instead of downgrading.
- **JWT (OAuth2 Resource Server, RS256) + a JSON login endpoint** instead of HTTP Basic or server-side sessions — stateless, fits the SPA + REST API, and shows modern Spring Security. Access tokens have a configurable TTL (2 hours by default, overridable via `JWT_ACCESS_TOKEN_TTL`) with no refresh token; signing keys are ephemeral (generated at startup, never in Git).
- **Single global access mode** instead of category-based routing — the task does not require routing, so any N distinct approvers may approve.
- **React + TypeScript** instead of Angular — Angular is preferred by the task but React is allowed; React was chosen to keep the focus on the backend.
- **In-process event via a domain port** (`FinalizationEventPublisher` → `InProcessFinalizationEventPublisher` over Spring's `ApplicationEventPublisher`) instead of a message broker — this is the task's "abstraction with an in-process implementation". The listener handles the event with `AFTER_COMMIT`, so a rollback never notifies.
- **EUR only** — single-currency assumption, so the threshold is computed on the nominal amount with no FX conversion.
- **Human-readable reference number** (`IA-2026-0001`) — generated from a PostgreSQL sequence and stored separately from the numeric `id`; the sequence is global (never reset per year), so numbers stay unique and gaps are harmless.
- **`PESSIMISTIC_WRITE`** for decision concurrency — a database row lock (`SELECT ... FOR UPDATE`) that serializes decisions, correct even with multiple instances; only the in-process event delivery assumes a single instance.

## Assumptions

- Any approver can approve any pending application (no assignment to specific approvers or categories).
- An author cannot approve or reject their own application.
- Each approver records at most one decision; decisions are immutable.
- A rejection rejects the application immediately; a late rejection after approval returns 409.
- If there are not enough distinct approvers, the application stays PENDING.
- Currency is always EUR; the threshold is `ceil(amount / 1000)`.

## Known limitations

- No registration, admin panel, or editing/deleting of applications.
- Event delivery is in-process only: a crash after commit can lose the event (no transactional outbox).
- Demo users are seeded in the same Flyway migration used for every environment.
- No end-to-end browser automation tests; the UI is checked manually.
- The service runs over HTTP for local/demo use only; a real deployment would use HTTPS (TLS). JWT access tokens are held only in memory with no refresh token, so a page refresh or a server restart logs the user out; the 2-hour TTL is a demo convenience — production would use a shorter TTL with a refresh-token flow.

## AI usage note

AI tools were used as assistants: ChatGPT helped analyze the task, draft the technical specification and plan the tasks; Cursor AI (mainly the Grok model) helped with the code. I made the design decisions, wrote and adjusted the code, ran every build and test, and fixed the issues found along the way.