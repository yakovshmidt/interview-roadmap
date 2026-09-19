# Implementation Plan

Interview Roadmap is delivered through small pull requests. The current delivery phase turns it
into Blueprint's private learning area while preserving track-level grants.

## Completed foundation

- Runnable React/Vite Algorithms roadmap and topic reader
- Reviewed Algorithms resources imported from the author's Notion export
- Java/Spring Boot application and PostgreSQL catalogue
- Docker Compose startup for database, backend, and frontend
- Google OIDC login with PostgreSQL-backed sessions
- Local username/email and PBKDF2 password authentication
- Active and suspended account states; track grants are the only curriculum entitlement
- Administrator allowlist and track-access admin page
- Track-grant table and backend grant command
- Local browser completion for the prototype
- PostgreSQL foundation for topic checkpoint completion

## Current delivery sequence

### Completed — Separate the public landing and Preparation Track

```text
feat(frontend): add the Blueprint landing
```

- Keep `/` public.
- Move granted tracks to `/roadmap`.
- Show `Preparation Track` only to learners with grants and to administrators.

### Completed — Remove account approval and simplify track grants

```text
refactor(identity): use grants as curriculum access
```

- Register Google users as active basic accounts.
- Remove approve/reject endpoints and UI.
- Keep suspension as the only account-level access stop.
- Show all registered users and available tracks.
- Let `ADMIN` preview all active tracks and topics without grants. (Completed)
- Grant or revoke a complete track.
- Preserve CSRF, audit, retry, loading, and error behavior.

### Completed — Move learner progress to the backend

```text
feat(progress): persist topic checkpoint completion
```

- [x] Add the PostgreSQL completion model and backend service.
- [x] Add authenticated progress endpoints with topic-access and checkpoint validation.
- [x] Connect authenticated roadmap and reader checkboxes to the API; retain browser storage only for local previews.

### PR 5 — Add hierarchical Algorithms foundations

Status: completed.

```text
feat(catalog): organize topics as a tree
```

- [x] Add parent-child topic relationships and ordered siblings.
- [x] Put Foundations and its existing materials inside Algorithms.
- [x] Render the hierarchy without changing the content bundle format.
- [x] Organize reviewed Algorithms materials into a dependency-aware learning path.

### Completed — Add the planned System Design roadmap

```text
feat(catalog): add system design roadmap
```

- Add System Design as a separately grantable active track.
- Add ten dependency-ordered sections and their planned material topics.
- Show every material as disabled `Coming soon` until reviewed content is authored.
- Do not add reader content or routing, schedules, per-topic grants, or vendor-specific tracks.

### Add the planned Behavioral roadmap

```text
feat(catalog): add behavioral roadmap
```

- Add Behavioral as a separately grantable active track.
- Add Foundations, Non-STAR, and STAR sections with a privacy-safe ordered question outline.
- Show every material as disabled `Coming soon` until reviewed content is authored.
- Keep the author's answers, employment stories, coaching feedback, and company notes outside the
  repository.
- Do not add reader content or routing, model answers, story persistence, or per-question grants.

### Add the Preparation Track overview and CV branch

```text
feat(frontend): add preparation track overview
```

- Replace the single long roadmap page with a granted-track overview and one route per track.
- Present Algorithms before System Design, then Behavioral and CV as parallel preparation.
- Add CV as a separately grantable active track with a concise `Coming soon` outline.
- Preserve backend-owned grants: learners never receive or infer ungranted track metadata.
- Keep the displayed path advisory; do not add prerequisites, automatic unlocking, or schedules.

### Add roadmap progress summaries

```text
feat(progress): summarize roadmap completion
```

- Derive overall and per-track completion from PostgreSQL checkpoint facts.
- Count only published material topics in accessible tracks, with equal weight per topic.
- Show accessible progress bars on the overview and each separate track page.
- Keep progress-loading failures non-blocking and retryable.
- Do not persist percentages or count sections and `Coming soon` topics.

### Refine product copy

```text
refactor(frontend): simplify product copy
```

- Remove repeated explanations where the heading or interface already communicates the action.
- Use one concise term for roadmap, track, account, and access states within each page.
- Keep educational instructions and curriculum titles unchanged.
- Replace prototype and implementation language with user-facing outcomes.

### Add minimal request observability

```text
feat(platform): add request metrics and safe error logs
```

- Add a validated request ID to every backend response and server-error log.
- Record safe Google-login success and failure events without identity or token data.
- Expose Actuator request metrics only to active administrators.
- Write structured ECS logs in production and keep local logs readable through Docker Compose.
- Defer dashboards, persistent metric storage, log aggregation, traces, and alerts.

### Add optional persistent login

```text
feat(identity): remember Google sessions
```

- Let the learner explicitly keep a Google session with a rolling 30-day inactivity timeout.
- Keep the session opaque, `HttpOnly`, and stored in PostgreSQL rather than frontend storage.
- Retain the browser-scoped cookie and 30-minute idle timeout when the option is not selected.
- Preserve sessions across ordinary container rebuilds by keeping the PostgreSQL volume.
- Start OAuth on the configured frontend origin so its state cookie and callback always share a host.

### Completed — Add local credentials

```text
feat(identity): add local credential authentication
```

- Register an active basic account with a unique username, unverified normalized email, and salted
  PBKDF2 password hash.
- Sign in by username or email through the existing PostgreSQL-backed session.
- Reuse `Remember me`, CSRF protection, and backend account-status checks.
- Keep Google independent; defer verified email, password recovery, and provider linking.
- Validate password confirmation in both the registration form and backend request boundary.

### Add the Job Search placeholder

```text
feat(catalog): add job search roadmap
```

- Add Job Search as a separately grantable active track after Behavioral and CV preparation.
- Keep the track empty until its scope and reviewed content are intentionally defined.
- Show Behavioral and CV converging into Job Search on the advisory overview.
- Align overall progress and the preparation graph without adding prerequisites or unlocking rules.

### Configure a personal roadmap graph

```text
feat(roadmap): configure per-user track graphs
```

- Store directed track edges per user and seed the previous preparation path as the backend default.
- Let an administrator replace a user's full graph through a CSRF-protected API.
- Reject malformed, duplicate, self-referencing, inaccessible, and cyclic edges before writing.
- Return only edges whose nodes remain accessible to the signed-in learner.
- Derive frontend stages from the API graph and keep exact predecessor labels visible.
- Let administrators graphically connect granted tracks from the user-access page, with equivalent
  button controls for keyboard users.
- Provide a free-position canvas where administrators drag granted-track cards and connect their
  input/output ports with directed arrows.
- Persist both directed edges and canvas coordinates so reopening the editor restores its layout.
- Represent Start and End as non-track terminal nodes, allow both terminal fan-out and convergence,
  and require every track to remain on a Start-to-End path.
- Reject cycles in both the editor and backend validation.
- Prevent duplicate, self-referencing, and cyclic draft connections before submission while keeping
  the backend authoritative.
- List learners and administrators separately in the admin UI, and let administrators configure
  their own included tracks and graph without weakening their system-wide material access.

### Add reusable roadmap templates

```text
feat(roadmap): add database-backed roadmap templates
```

- Store templates, included tracks, node positions, directed edges, and terminal connections in
  PostgreSQL.
- Seed one `FAANG preparation` template.
- Expose administrator-only versioned CRUD contracts for future template management screens.
- Let an administrator apply a template from a user's graph editor.
- Reconcile track selection and the graph atomically; reject stale user or template versions.

## Later, only when needed

- Quiz-attempt history and scoring
- Additional interview tracks after CV
- Optional email notification after a future community application is submitted
- Production Caddy/VPS deployment and backups
- Content administration
- Per-topic access or scheduled pacing
- Payments and subscriptions

Each later item requires a new product slice. Weeks and releases are not assumed to return.

## Verification checkpoints

The owner reviews the product after:

1. Catalogue schema simplification and clean database replay.
2. Learner granted-track API.
3. Administrator track-grant interface.
4. End-to-end login → grant → protected topic journey.
5. Production deployment before inviting paying users.
