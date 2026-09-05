# ADR 0009: Persist topic checkpoint progress

- Status: Accepted
- Date: 2026-09-05

## Context

The first frontend prototype kept completion checkboxes in browser storage. That made the roadmap
interactive before authentication existed, but progress did not follow a learner between browsers
or devices and could not become part of the authenticated learning experience.

The current product needs only a durable completed-or-incomplete fact. It does not need quiz
attempt history, scores, schedules, or stored aggregate percentages.

## Decision

PostgreSQL stores one row for each completed checkpoint, scoped by learner and topic:

```text
(user_id, topic_id, checkpoint_key) -> completed_at
```

The composite primary key prevents duplicate completion facts. Absence of a row means incomplete.
Topic progress and track progress are derived from completed checkpoint keys and the current
authored content; aggregate percentages are not stored.

Checkpoint keys are stable identifiers authored in the topic resource bundle. The future HTTP
boundary must verify that the authenticated learner may access the topic and that the checkpoint
key belongs to its current material before changing progress.

This decision supersedes ADR 0001 only for completion storage. The API and frontend migration are
separate, small delivery steps; browser storage remains temporarily active until both are complete.

## Consequences

- Progress follows the authenticated learner across browsers and devices.
- Removing a user or topic removes its completion rows through foreign-key cascades.
- Concurrent duplicate writes are rejected by the database primary key.
- Content authors must preserve checkpoint keys when editing text or ordering.
- Historical attempts, scores, and progress snapshots remain out of scope.
