# Architecture

## Purpose

Blueprint is a public career-community site with a private Interview Roadmap. Google or local
credentials create an account, while an administrator grants access to complete
interview-preparation tracks.

The current access model is defined by
[ADR 0008](decisions/0008-use-track-grants-as-learner-entitlement.md), which supersedes part of
[ADR 0007](decisions/0007-simplify-track-topic-access.md). Topic checkpoint persistence is defined
by [ADR 0009](decisions/0009-persist-topic-checkpoint-progress.md), which supersedes the temporary
local-progress part of [ADR 0001](decisions/0001-frontend-only-algorithms-prototype.md). Classpath
curriculum storage is defined by [ADR 0002](decisions/0002-resource-backed-curriculum.md). Local
credential authentication is defined by
[ADR 0010](decisions/0010-add-local-credentials-alongside-google.md).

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
├── catalog                    tracks, topics, current curriculum resources
└── progress                   learner checkpoint completion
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
| Learner checkpoint progress | PostgreSQL |
| Track and topic ordering | PostgreSQL `position` columns |
| Current learning content | Reviewed classpath resources referenced by `topic.resource_path` |
| Content history and rollback | Git |
| Infrastructure | Docker Compose and repository configuration |

## Core distinctions

```text
Role             Is this person an administrator?
Track grant      Which interview tracks may this person access?
Topic            What ordered subject and current content appear inside a track?
```

Login does not grant a track. A track grant exposes all active topics and disabled coming-soon topic
metadata inside that track; the
`ADMIN` role bypasses grants so the owner can read every active track. An administrator may still
remove a track from their personal roadmap without changing that authorization.

## Primary flow

```mermaid
flowchart TD
    Login[Google or credential sign-in] --> Account[Active basic account]
    Account --> Grant[Administrator grants Algorithms]
    Grant --> Home[Granted tracks on learner home]
    Home --> Topic[Open an active topic]
    Topic --> Content[Read article, solve problems, use quiz]
```

## Security boundary

- Google tokens and credential hashes stay server-side; the browser receives an opaque session
  cookie.
- State-changing requests require CSRF protection.
- Every protected catalogue request requires either an active grant for the requested track or the
  `ADMIN` role, and verifies that the requested topic belongs to that track.
- Unavailable content is not serialized to an unauthorized user.
- Frontend route guards improve navigation but never provide authorization.
- Administrator changes are audited.
- Secrets remain outside Git and container layers.

## Fixed decisions for the current MVP

1. One monorepo and one Java modular monolith.
2. Server-side sessions stored in PostgreSQL.
3. Flyway plus Spring Data JPA with Hibernate schema validation only.
4. `track` and `topic` are the curriculum domain terms and database table names.
5. A track grant exposes every active topic and disabled coming-soon topic metadata in that track.
6. Each material topic points to one current classpath resource bundle; section topics organize the
   tree without owning content.
7. PostgreSQL stores completed topic checkpoint facts; aggregate progress is derived.
8. Same-origin browser routing through Vite locally and Caddy in production.
9. Docker Compose on one VPS; Kubernetes is deferred.
10. Pull requests only; no direct push to `main`.
11. Google accounts are active by default; track grants are the learner curriculum entitlement.
12. Administrators may access every active track without grants and independently choose which
    tracks appear in their personal roadmap.
13. Google OIDC and local credentials create the same server-side session; unverified local emails
    never bootstrap administrators or auto-link providers.

Reversing these decisions requires a short ADR and a dedicated pull request.
