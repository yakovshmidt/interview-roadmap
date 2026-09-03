# Architecture

## Purpose

Interview Roadmap is a curated learning platform. An administrator controls who
may access each interview track and which ordered content releases are available
to each learner. The MVP publishes Algorithms first while keeping future tracks
visible as placeholders.

The first executable checkpoint is the temporary
[frontend-only Algorithms prototype](decisions/0001-frontend-only-algorithms-prototype.md).
It validates the local learning experience without replacing the production architecture.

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
    API --> Outbox[(Notification outbox)]
    Worker[Scheduled email worker] --> Outbox
    Worker --> Email[Email provider]
    Admin[Administrator] --> Browser
    Learner[Learner] --> Browser
```

The browser never connects directly to PostgreSQL. The backend owns access,
availability, ordering, progress, scoring, and auditing rules.

## Repository structure

```text
interview-roadmap/
├── backend/                    Java and Spring Boot
│   ├── src/main/java/
│   ├── src/main/resources/
│   │   └── db/migration/       Flyway SQL
│   └── src/test/
├── frontend/                   React, TypeScript, and Vite
│   ├── src/
│   └── e2e/
├── infra/
│   ├── docker/                 local and production Compose assets
│   ├── caddy/                  routing and HTTPS configuration
│   └── scripts/                backup and deployment scripts
├── docs/                       architecture and product decisions
├── .github/                    PR templates and Actions workflows
└── README.md
```

The frontend and backend are independently buildable but stay in one repository
so API, UI, infrastructure, and documentation changes can be reviewed together
when a vertical feature requires it.

## Runtime architecture

The MVP is a modular monolith:

```text
Caddy
├── React static assets
└── reverse proxy
    ├── /api/*
    ├── /oauth2/*
    └── /login/oauth2/*
         ↓
Spring Boot
├── identity
├── catalog
├── releases
├── learning
├── progress
├── quizzes
├── notifications
└── admin
     ↓
PostgreSQL
```

There are no microservices, message broker, Redis, or Kubernetes in the MVP.
The application can be separated later only when real scaling or ownership
boundaries require it.

## Sources of truth

| Concern | Source of truth |
| --- | --- |
| Database schema | Flyway SQL migrations |
| Database access types | Spring Data JPA entities and repositories mapped to the Flyway schema |
| API behavior | Java use cases and checked OpenAPI contract |
| Browser API types | Generated from OpenAPI |
| User access | PostgreSQL grants and assignments |
| Learning content | Versioned curriculum resources in the repository |
| Published content catalogue | PostgreSQL revisions referencing a resource path and checksum |
| Author drafts | Reviewed Markdown derived from the Notion export |
| Infrastructure | Docker/Compose/Caddy files in the repository |
| Deployed version | Immutable GHCR image digest |

## Core distinctions

The implementation must preserve these separate concepts:

```text
Account status      Can this person use the application?
Role                Is this person a learner or administrator?
Track grant         Which interview directions may they enter?
Release assignment  Which concrete material is currently available?
Progress            What did they complete in that assignment?
Subscription        Future billing entitlement; not an MVP access rule
```

Combining these concepts into one `hasAccess` flag would make manual releases,
revisits, revocation, and future subscriptions difficult to implement safely.

## Primary flow

```mermaid
flowchart TD
    Login[Google sign-in] --> Pending[PENDING access request]
    Pending --> Approval[Administrator approval]
    Approval --> Shared[Shared Start here release]
    Approval --> Grant[Algorithms track grant]
    Grant --> Foundation[Algorithms foundation release]
    Grant --> Manual[Manual weekly release assignment]
    Manual --> Read[Read article]
    Manual --> Solve[Solve problem]
    Manual --> Quiz[Submit quiz]
    Read --> Progress[Assignment progress]
    Solve --> Progress
    Quiz --> Progress
```

## Security boundary

- Google and session tokens remain server-side.
- The browser receives an opaque secure session cookie.
- Every content request re-checks account, grant, assignment, and availability.
- Frontend route guards are user experience, not authorization.
- Closed paid content is not serialized to unauthorized users.
- Administrator actions are audited.
- Secrets live outside Git and container layers.

## Architecture decisions

The following are fixed for the first implementation:

1. One monorepo and one modular backend application.
2. Java sessions in PostgreSQL rather than JWT in browser storage.
3. Flyway plus Spring Data JPA/Hibernate, with Hibernate schema validation only.
4. Progress per assigned release item rather than global content completion.
5. Immutable published content revisions and releases.
6. A hidden shared track for global onboarding material.
7. Same-origin browser routing through Vite locally and Caddy in production.
8. Docker Compose on one VPS; Kubernetes deferred.
9. Pull requests only; no direct push to `main`.

Any reversal of these decisions requires a short architecture decision record
and a dedicated pull request.
