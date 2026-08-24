# Backend Architecture

## Runtime shape

The backend is a single Java and Spring Boot modular monolith. It owns every
business rule, including authentication state, track access, release
availability, progress, and quiz scoring. React never connects directly to
PostgreSQL and never decides whether paid content is accessible.

The initial runtime contains one application process and one PostgreSQL
database. Redis, Kafka, microservices, and Kubernetes are intentionally absent.

## Package structure

The code is organized by business feature rather than global technical layers.

```text
backend/
├── build.gradle.kts
├── settings.gradle.kts
└── src/
    ├── main/
    │   ├── java/com/interviewroadmap/
    │   │   ├── InterviewRoadmapApplication.java
    │   │   ├── shared/
    │   │   │   ├── api/
    │   │   │   ├── security/
    │   │   │   ├── persistence/
    │   │   │   └── time/
    │   │   ├── identity/
    │   │   ├── catalog/
    │   │   ├── releases/
    │   │   ├── learning/
    │   │   ├── progress/
    │   │   ├── quizzes/
    │   │   ├── notifications/
    │   │   └── admin/
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    └── test/
```

Each feature may contain:

```text
api/          HTTP request/response types and controllers
application/  use cases and application-owned input/output ports
domain/       rules, state transitions, and domain values
persistence/  jOOQ adapters implementing application-owned ports
```

Source dependencies point toward product policy:

```text
api ─────────→ application ─────────→ domain
persistence ─→ application ports ───→ domain
composition root ─→ api + application + persistence
```

The Spring composition root is the outer wiring exception: it constructs application
implementations and wires adapters to their ports. Product policy in domain and application
code, including contracts and implementations, contains no Spring, HTTP, jOOQ, or generated
types. The `shared` package remains deliberately small. ArchUnit tests enforce these
directions and feature boundaries.

## Persistence

- PostgreSQL is the system of record.
- Flyway SQL migrations are the schema source of truth.
- jOOQ generates type-safe database access from that schema.
- jOOQ generated records never leave the persistence layer.
- API DTOs and domain types are written explicitly.
- A mutating use-case contract defines the transaction scope; a Spring adapter or
  decorator applies it around the framework-free implementation.
- Read-heavy screens may use CQRS-lite adapters that map SQL results directly to
  application-owned read models.
- H2 is not used in tests because it cannot validate PostgreSQL locking,
  constraints, `timestamptz`, and production SQL behavior.

## Authentication and sessions

The web application uses Google OpenID Connect through Spring Security.

- Google tokens remain server-side.
- The browser receives an opaque `HttpOnly`, `Secure`, `SameSite=Lax` session
  cookie.
- Spring Session JDBC stores sessions in PostgreSQL so a backend restart does
  not log every learner out.
- State-changing requests require CSRF protection.
- Production and local development are same-origin from the browser's point of
  view: Caddy and the Vite development proxy forward API and OAuth paths.
- The initial administrator is identified by an email allowlist supplied as an
  environment secret. No administrator password is committed to source code.

Account state, role, track access, and release assignment are independent:

```text
Account status:  PENDING | ACTIVE | REJECTED | SUSPENDED
Role:            USER | ADMIN
Track grant:     access to Algorithms, Java, and so on
Assignment:      access to one concrete content release
```

An active user does not automatically receive every track or every release.

## Content and release rules

- `Start here` is represented by a hidden shared track rather than special-case
  nullable relationships.
- A track grant exposes the track shell and its automatically assigned
  foundation release.
- Weekly and monthly releases remain manually assigned.
- Published releases reference immutable content revisions.
- Corrections create a new revision and release version.
- `availableFrom` is evaluated by queries; no scheduled unlock job is required.
- Unavailable paid content returns `404` to avoid exposing the catalogue.
- CORE items count toward progress; STRETCH and OPTIONAL items do not block
  completion.
- Progress belongs to a release assignment item. The same coding problem can
  therefore appear again as an independent revisit task.

## Errors

API errors use `application/problem+json` and contain:

```json
{
  "type": "https://interview-roadmap.dev/problems/account-pending",
  "title": "Account approval is pending",
  "status": 403,
  "code": "ACCOUNT_PENDING",
  "traceId": "..."
}
```

Expected business conflicts return explicit `409` responses. Validation errors
return `400`. Authentication and authorization failures remain distinct.

## Notifications

Email delivery is not part of the critical user transaction. Signup, approval,
and assignment use cases write an event to `notification_outbox` in the same
database transaction. A small scheduled worker sends pending messages and
retries temporary failures.

This avoids losing a registration because an email provider was temporarily
unavailable.

## Testing strategy

### Unit tests

- Account state transitions
- Release publishing rules
- CORE, STRETCH, and OPTIONAL progress
- Quiz scoring and completion policies
- Automatic shared/foundation assignments

### PostgreSQL integration tests

Testcontainers starts a real PostgreSQL database for:

- Flyway migration from an empty database
- jOOQ commands and queries
- Uniqueness and check constraints
- Idempotent completion and quiz submission
- Scheduled availability
- Concurrent approval and assignment attempts

### Security tests

Every protected endpoint is tested as:

- Visitor
- Pending user
- Active user without a track grant
- User with grant but without assignment
- User with a future assignment
- Active assigned learner
- Administrator
- Suspended or revoked learner

### Contract and architecture tests

- HTTP response schemas and Problem Details
- OpenAPI compatibility
- ArchUnit feature-boundary rules
- End-to-end happy paths with a mocked OIDC identity, never real Google in CI

## Explicit non-goals for the first release

- JWT tokens stored in the browser
- Multiple backend services
- Redis-backed sessions
- Automatic subscription-based access
- Cohorts or group assignments
- Free-text quiz grading
- AI-generated learning plans
