# Implementation Plan

Interview Roadmap is delivered through small pull requests. The repository owner reviews and
merges every PR. The current plan follows the simplified model in ADR 0007.

## Completed foundation

- Runnable React/Vite Algorithms roadmap and topic reader
- Reviewed Algorithms resources imported from the author's Notion export
- Java/Spring Boot application and PostgreSQL catalogue
- Docker Compose startup for database, backend, and frontend
- Google OIDC login with PostgreSQL-backed sessions
- Pending, active, rejected, and suspended account states
- Administrator allowlist, approval/rejection API, and minimal admin page
- Track-grant table and backend grant command
- Local browser completion for the prototype

## Current delivery sequence

### PR 1 — Simplify the architecture contract

```text
docs: simplify curriculum access to tracks and topics
```

- Adopt `track` and `topic` as the only curriculum hierarchy.
- Define one current resource bundle per topic.
- Remove versions, releases, schedules, subscriptions, and per-topic grants from the active plan.
- Record the reversal in ADR 0007.

### PR 2 — Simplify catalogue persistence

```text
refactor(catalog): rename tracks and topics and remove content versions
```

- Rewrite the pre-baseline Flyway catalogue migrations.
- Rename `learning_track` to `track` and `learning_module` to `topic`.
- Move `resource_path` and checksum onto `topic`.
- Rename matching Java entities, repositories, services, DTOs, and tests.
- Keep classpath article/problem/resource/quiz parsing behavior unchanged.
- Verify a clean PostgreSQL rebuild; document that the local volume must be recreated.

### PR 3 — Expose granted learner tracks

```text
feat(catalog): list tracks granted to the current learner
```

- Add `GET /api/v1/learn/tracks`.
- Return only active grants, active tracks, and active topics in global order.
- Cover visitor, pending, no-grant, granted, revoked, suspended, another user's grant, and a grant
  for another track.

### PR 4 — Add track grants to the admin page

```text
feat(admin): manage learner track grants
```

- Show available active tracks for an active learner.
- Grant or revoke a complete track.
- Preserve CSRF, audit, retry, loading, and error behavior.

### PR 5 — Show the learner's granted roadmap

```text
feat(frontend): show granted tracks and topics
```

- Use session state and the learner tracks API on the home page.
- Show an empty state for an active learner without grants.
- Render granted tracks and topics in backend order.
- Keep the current minimalist visual language.

### PR 6 — Protect topic content

```text
feat(catalog): protect learner topic content
```

- Add `GET /api/v1/learn/tracks/{trackKey}/topics/{topicKey}`.
- Recheck that the current user owns the grant, the grant targets the requested track, and the
  topic belongs to that track.
- Apply the same rule to administrators using learner endpoints.
- Do not serialize unavailable catalogue metadata.
- Switch the reader from the local preview route to the protected endpoint.

## Later, only when needed

- Server-side completion and quiz-attempt history
- Additional interview tracks
- Email notification for pending registrations
- Production Caddy/VPS deployment and backups
- Content administration
- Per-topic access, personalized order, or scheduled pacing
- Payments and subscriptions

Each later item requires a new product slice. Weeks and releases are not assumed to return.

## Verification checkpoints

The owner reviews the product after:

1. Catalogue schema simplification and clean database replay.
2. Learner granted-track API.
3. Administrator track-grant interface.
4. End-to-end login → approval → grant → protected topic journey.
5. Production deployment before inviting paying users.
