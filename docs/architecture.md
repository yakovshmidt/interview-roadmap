# Architecture

## Purpose

Interview Roadmap is a curated learning platform. An administrator approves users and grants
access to interview tracks. Each granted track exposes its ordered topics and their current
learning materials.

The simplified model is defined by
[ADR 0007](decisions/0007-simplify-track-topic-access.md). The temporary local-progress behavior is
defined by [ADR 0001](decisions/0001-frontend-only-algorithms-prototype.md), and classpath curriculum
storage by [ADR 0002](decisions/0002-resource-backed-curriculum.md).

Detailed documents:

- [Product and navigation](product-structure.md)
- [Algorithms content mapping](content-plan.md)
- [Frontend architecture](frontend-architecture.md)
- [Backend architecture](backend-architecture.md)
- [Data model](data-model.md)
- [API and interaction flows](api-flows.md)
- [Infrastructure](infrastructure.md)
- [Engineering standards](engineering-standards.md)
- [Implementation plan](implementation-plan.md)

## System overview

```mermaid
flowchart LR
    Browser[React application] -->|HTTPS / JSON| API[Spring Boot modular monolith]
    API --> DB[(PostgreSQL)]
    API --> Google[Google OpenID Connect]
    Admin[Administrator] --> Browser
    Learner[Learner] --> Browser
```

The browser never connects directly to PostgreSQL. The backend owns authentication, account
status, roles, track grants, topic availability, and ordering.

## Repository structure

```text
interview-roadmap/
├── backend/                    Java and Spring Boot
├── frontend/                   React, TypeScript, and Vite
├── infra/                      Docker Compose and future production routing
├── docs/                       architecture and product decisions
└── .github/                    pull-request and CI workflows
```

Frontend and backend remain independently buildable in one repository so an end-to-end behavior
can be reviewed atomically when required.

## Runtime architecture

The MVP is one modular monolith:

```text
Browser
  ↓ same-origin HTTP
Spring Boot
├── identity                   login, account status, roles, track grants
└── catalog                    tracks, topics, current curriculum resources
  ↓
PostgreSQL
```

There are no microservices, message broker, Redis, Kubernetes, billing service, release scheduler,
or content-management system in the MVP.

## Sources of truth

| Concern | Source of truth |
| --- | --- |
| Database schema | Flyway SQL migrations |
| Database mappings | Spring Data JPA entities validated against Flyway |
| API and access behavior | Java services and checked HTTP contracts |
| User account and track access | PostgreSQL |
| Track and topic ordering | PostgreSQL `position` columns |
| Current learning content | Reviewed classpath resources referenced by `topic.resource_path` |
| Content history and rollback | Git |
| Infrastructure | Docker Compose and repository configuration |

## Core distinctions

```text
Account status   Can this person use the learning application?
Role             Is this person an administrator?
Track grant      Which interview tracks may this person access?
Topic            What ordered subject and current content appear inside a track?
```

Account approval does not implicitly grant every track. A track grant exposes all active topics
inside that track; there is no second release or assignment permission.

## Primary flow

```mermaid
flowchart TD
    Login[Google sign-in] --> Pending[PENDING user]
    Pending --> Approval[Administrator approval]
    Approval --> Grant[Administrator grants Algorithms]
    Grant --> Home[Granted tracks on learner home]
    Home --> Topic[Open an active topic]
    Topic --> Content[Read article, solve problems, use quiz]
```

## Security boundary

- Google tokens stay server-side; the browser receives an opaque session cookie.
- State-changing requests require CSRF protection.
- Every protected catalogue request checks that the current user owns an active grant for the
  requested track and that the requested topic belongs to that track.
- Administrators do not bypass grants on learner endpoints; a future admin preview is separate and
  audited.
- Unavailable content is not serialized to an unauthorized user.
- Frontend route guards improve navigation but never provide authorization.
- Administrator changes are audited.
- Secrets remain outside Git and container layers.

## Fixed decisions for the current MVP

1. One monorepo and one Java modular monolith.
2. Server-side sessions stored in PostgreSQL.
3. Flyway plus Spring Data JPA with Hibernate schema validation only.
4. `track` and `topic` are the curriculum domain terms and database table names.
5. A track grant exposes every active topic in that track.
6. Each topic points to one current classpath resource bundle; updates apply to every learner.
7. Completion remains local to the prototype browser until separately redesigned.
8. Same-origin browser routing through Vite locally and Caddy in production.
9. Docker Compose on one VPS; Kubernetes is deferred.
10. Pull requests only; no direct push to `main`.

Reversing these decisions requires a short ADR and a dedicated pull request.
