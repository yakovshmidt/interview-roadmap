# ADR 0007: Simplify Curriculum Access to Tracks and Topics

## Status

Accepted on 2026-09-03, before the database baseline and before production use.

## Context

The original blueprint separated track grants from weekly releases and kept immutable versions of
topics and release contents. That design supports scheduled, learner-specific programmes, but the
first product does not need those workflows. Implementing them now would add tables, APIs, admin
screens, and access rules before the simpler learning experience has been validated.

The development database is disposable. The initial Flyway migrations may therefore be rewritten
and replayed from an empty database under the repository's pre-baseline migration policy.

## Decision

Use these domain terms consistently:

```text
User ── TrackGrant ── Track ── Topic ── current resource bundle
```

- Store curriculum metadata in `track` and `topic` tables.
- A `track_grant` gives its active user access to every active topic belonging to that exact
  track.
- Order tracks and topics globally with `position`; there is no per-user ordering.
- Store the current classpath `resource_path` and checksum directly on `topic`.
- Updating a topic resource updates that topic for every learner with access.
- Keep account approval and track grants separate.
- Apply the same user-bound grant rule to learner endpoints for administrators. Any future admin
  preview is a separate, explicitly authorized and audited endpoint.
- Keep completion state in the browser for the local prototype under ADR 0001.
- Do not implement content versions, releases, scheduled unlocks, subscriptions, grant expiry, or
  per-topic grants now.

The backend remains the authority for account status, track grants, and topic availability. Hiding
a link in React is not authorization.

## Consequences

- The data model and admin workflow are substantially smaller.
- An administrator grants a track once instead of assembling a weekly release.
- Existing `learning_track`, `learning_module`, and `learning_module_version` names will be replaced
  by `track` and `topic` in one schema-and-code refactor.
- Existing references to release assignment and immutable content revisions are removed from the
  active plan. The open release-assignment PR must not be merged.
- A content edit affects all eligible learners after deployment. Git history remains the rollback
  mechanism for authored resources.
- Historical content snapshots, learner-specific pacing, and scheduled availability require a new
  product decision and ADR if they become necessary.

## Migration and recovery

Rewrite the pre-baseline Flyway catalogue migrations, delete the disposable local PostgreSQL
volume, and verify a clean migration replay plus Hibernate schema validation. Recovery before
merge is branch rollback; after merge it is a forward fix or reverting the application commit and
recreating the disposable database.
