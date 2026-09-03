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
│   │   │   ├── controller/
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
controller/       routing, HTTP request handling, and transport-to-service conversion
config/           Spring composition root and explicit bean definitions
service/          feature use cases, transactions, and business orchestration
  mapper/         reusable business and service-model mapping
  validator/      business and service-input validation
repository/       feature-owned Spring Data repositories and storage adapters
model/
  entity/         business entities, whether currently loaded from resources or later from a database
  request/        endpoint input DTOs, added only when an endpoint accepts input
  response/       endpoint output DTOs
```

Source dependencies point toward product policy:

```text
controller ────────→ service ───────→ feature repositories ─→ model
repository adapters ────────────────────────────────────────→ model
composition root ─→ service + repository adapters
```

Feature `config` packages are the Spring composition roots and define explicitly constructed
application beans, including feature services. Framework-managed infrastructure such as Spring
Data repositories may continue to use framework discovery. Controllers contain routing, HTTP
request handling, and only the conversion needed to call a service; they do not own business
validation or orchestration.

A database-backed service owns its business orchestration and `@Transactional` boundary and may
use feature-owned Spring Data repositories and JPA entities directly. Reusable business mappers
and validators belong under `service/mapper` and `service/validator`. Repositories contain
persistence operations rather than business orchestration. JPA entities live in `model/entity`
and never cross into controller requests or responses. Separate ports and adapters remain
appropriate for real alternate sources, such as immutable classpath curriculum. The `shared`
package remains deliberately small.

## Persistence

- PostgreSQL is the system of record.
- Flyway SQL migrations are the schema source of truth.
- Before the database baseline, the initial migration set may be rewritten with owner
  approval and verified from an empty database. The baseline starts at the earliest of an
  owner decision, first production deployment, or first non-disposable shared database and
  is recorded in an ADR. From that point, migrations are append-only and existing checksums
  never change.
- Spring Data JPA and Hibernate map persistence entities to that schema; Hibernate validates the
  mapping but never creates or alters production tables (`ddl-auto=validate`).
- JPA persistence entities remain inside feature service and repository layers and never become
  API models.
- JPA and jOOQ are not mixed. Moving to jOOQ later requires a dedicated ADR and migration PR.
- API DTOs and domain types are written explicitly.
- A mutating feature service defines the transaction scope with `@Transactional`.
- Access-grant transactions lock administrator and target users in UUID order, then
  lock the learning track. Future mutations spanning these records must preserve
  this order so authorization and availability are rechecked without deadlocks.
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
- REQUIRED items count toward progress; RECOMMENDED and OPTIONAL items do not block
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
- REQUIRED, RECOMMENDED, and OPTIONAL progress
- Quiz scoring and completion policies
- Automatic shared/foundation assignments

### PostgreSQL integration tests

Testcontainers starts a real PostgreSQL database for:

- Flyway migration from an empty database
- After the database baseline, Flyway upgrade from the last ADR-recorded deployed migration
  set with representative rows, followed by data and constraint validation
- Spring Data JPA mappings and repository queries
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
