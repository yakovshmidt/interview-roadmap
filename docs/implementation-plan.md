# Implementation Plan

The project is delivered as a sequence of small pull requests. No agent merges a
PR unless the user explicitly requests it.

## Prototype 0: local Algorithms experience

Before the production phases below, deliver the temporary frontend-only checkpoint from
[ADR 0001](decisions/0001-frontend-only-algorithms-prototype.md):

1. Build one runnable Algorithms roadmap at `/`.
2. Route Arrays and Lists to its own local topic checkpoint with scoped progress.
3. Add the responsive topic reader without changing the reviewed curriculum data.
4. Add the reviewed Notion article, tasks, quiz, and resources in a content-only change.
5. Review the routed experience locally before adding backend or authentication.
6. Add later Algorithms topics in separate content PRs.

The production phases remain the evolution path after this checkpoint is accepted.

## Phase 0: Blueprint and workflow

### PR 1 — Technical blueprint

```text
docs: define technical architecture
```

Scope:

- Product and frontend information architecture
- Notion content mapping
- Backend module boundaries
- Data model
- API and interaction sequences
- Infrastructure and deployment shape
- Code style, CI/CD, and review workflow
- Step-by-step delivery plan

No application runtime code is introduced.

### PR 2 — Repository workflow

```text
chore: add repository contribution workflow
```

Scope:

- Pull request template
- Issue/config templates only if useful
- Markdown validation
- Documented GitHub ruleset
- Dependabot skeleton for ecosystems that already exist

## Phase 1: Executable foundations

### PR 3 — Backend scaffold

```text
chore(backend): bootstrap Spring Boot application
```

Scope:

- Java 26 toolchain
- Spring Boot and Gradle wrapper
- Google Java formatting
- Package boundary skeleton
- `/actuator/health`
- One application-context test
- Backend CI job

No database or authentication behavior yet.

### PR 4 — Frontend scaffold

```text
chore(frontend): bootstrap React application
```

Scope:

- React, TypeScript, and Vite
- Strict TypeScript configuration
- ESLint, Prettier, Vitest
- Router and application providers
- Empty route shell and error boundary
- Frontend CI job

### Transition — Reviewed curriculum resources

Before database-backed catalogue work, add each reviewed topic as backend Markdown and
YAML resources according to [ADR 0002](decisions/0002-resource-backed-curriculum.md).
This keeps authored text reviewable without introducing an API or PostgreSQL persistence.

### PR 5 — Design foundations

```text
feat(frontend): add application shell and design tokens
```

Scope:

- Typography, spacing, color, and prose tokens
- Header and responsive layout
- Reusable native controls
- Loading, error, empty, and unavailable states
- Visual regression screenshots for key widths

## Phase 2: Static product experience

### PR 6 — Learning hub

```text
feat(frontend): add learning hub
```

Scope:

- Shared Start here list
- Track choice
- Algorithms available state
- Placeholders for future tracks
- Pending page
- Short fixtures only

### PR 7 — Algorithms roadmap

```text
feat(frontend): add algorithms roadmap
```

Scope:

- Current release summary
- Module outline
- Progress and locked-state presentation
- Route from hub to `/learn/algorithms`

### PR 8 — Content reader

```text
feat(frontend): add content reading layout
```

Scope:

- Responsive track outline
- Markdown, code, tables, and table of contents
- A short representative Arrays and Lists fixture
- Previous and next navigation
- Accessibility tests

The full Notion content is not included in this PR.

## Phase 3: Database and first vertical slice

### PR 9 — Local PostgreSQL

```text
chore(infra): add local PostgreSQL Compose service
```

Scope:

- Local Compose file
- `.env.example`
- Database health check and volume
- Development instructions

### PR 10 — Catalogue schema

```text
feat(catalog): add tracks and versioned content schema
```

Scope:

- Initial Flyway migration
- Spring Data JPA persistence mappings and repository
- Shared and Algorithms seed records
- Testcontainers integration tests

### PR 11 — Content read API

```text
feat(learning): expose algorithms read model
```

Scope:

- First OpenAPI contract
- Track roadmap and content reader endpoints
- Generated frontend API types
- MSW fixtures matching the contract
- Static screens switched to API data

### PR 12 — Completion vertical slice

```text
feat(progress): persist item completion
```

Scope:

- Release assignment and progress tables
- Idempotent completion endpoint
- Optimistic checkbox and rollback
- Backend integration and frontend behavior tests

This is the first complete browser → Java → PostgreSQL feature.

## Phase 4: Access and administration

### PR 13 — Google authentication

```text
feat(identity): add Google sign-in and pending users
```

Scope:

- OIDC login
- Server-side session cookie
- Pending user state
- Administrator allowlist
- Mocked OIDC tests

### PR 14 — Approval workflow

```text
feat(admin): approve users and grant tracks
```

Scope:

- Account status as the approval source of truth
- Minimal pending-user list
- Approve/reject use cases
- Shared and Algorithms grants
- Audit records

### PR 15 — Manual releases

```text
feat(releases): assign content releases to users
```

Scope:

- Draft/published release behavior
- Administrator assignment screen
- Scheduled availability
- Learner release view

## Phase 5: Author content

### PR 16 — Import pipeline

```text
feat(content): add idempotent Markdown import
```

Scope:

- Stable keys and content hashes
- Draft revision import
- Article/problem/quiz/resource decomposition
- Import validation report

### PR 17 — Algorithms foundations

```text
content(algorithms): import foundation articles
```

Scope:

- LeetCode problem-solving framework
- Time complexity
- Space complexity
- Mock interview guidance

### PR 18 — Arrays and Lists release

```text
content(algorithms): publish arrays and lists release
```

Scope:

- Editorially reviewed article
- Structured quiz
- Problem library entries
- Draft Week 1 release template

Additional Algorithms subjects arrive in separate content PRs so they can be
reviewed carefully.

## Phase 6: Notifications and quizzes

### PR 19 — Email outbox

```text
feat(notifications): notify admin and learners
```

### PR 20 — Quiz attempts

```text
feat(quizzes): submit and score structured quizzes
```

## Phase 7: Production delivery

### PR 21 — Production containers

```text
chore(infra): add production containers
```

### PR 22 — Container publishing

```text
chore(ci): publish scanned images to GHCR
```

### PR 23 — Manual VPS deployment

```text
chore(cd): deploy a selected release to the VPS
```

## Review checkpoints

The user reviews the product at these checkpoints:

1. Blueprint before runtime code.
2. Static learning hub before backend integration.
3. Arrays and Lists reader before importing full content.
4. First completion vertical slice before authentication complexity.
5. Admin release flow before adding payment integration.
6. Production deployment before accepting paying users.

Plans may change at a checkpoint. Later phases are deliberately not implemented
in advance.
