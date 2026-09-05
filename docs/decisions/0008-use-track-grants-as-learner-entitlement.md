# ADR 0008: Use Track Grants as the Learner Entitlement

## Status

Accepted on 2026-09-05, before the database baseline and before production use. This ADR supersedes
ADR 0007 where it required account approval, global flat topic ordering, and grants for
administrators.

## Decision

- Google login creates an active basic account.
- A learner can access a track only through an active `track_grant`.
- The `ADMIN` role can access every active track and topic without grants.
- Topics form an adjacency-list tree and siblings are ordered by `position`.
- The public Blueprint landing remains available without curriculum access.
- Account suspension remains a separate future safety action.

There are no approval, rejection, subscription, payment, scheduled release, or per-topic grant
workflows in this phase.

## Consequences

The administrator manages one access concept instead of approving an account and then granting a
track. An administrator can preview the complete learner experience from one account. Backend
authorization continues to protect direct track and topic requests; hiding navigation is not an
access control.

## Migration and recovery

The database is still pre-baseline and disposable. Initial Flyway migrations may be consolidated,
then verified by recreating PostgreSQL from empty. Before production, recovery is branch rollback
and a clean local database replay.
