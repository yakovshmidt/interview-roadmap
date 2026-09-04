# ADR 0003: Use Spring Data JPA for initial persistence access

## Status

Accepted before the database baseline.

The framework-free service and mandatory persistence-port parts of this decision are superseded
by ADR 0006. The Spring Data JPA and Flyway decisions remain active.
The immutable topic-version model is superseded by
[ADR 0007](0007-simplify-track-topic-access.md).

## Context

The first catalogue query is a simple exact lookup across a track, topic, and classpath resource.
The project is operated by one developer and needs an approach that is easy to read, debug, and
extend with ordinary CRUD workflows.

The earlier plan selected jOOQ. That adds generated-code and SQL-codegen maintenance before the
product has query patterns that require it.

## Decision

Use Spring Data JPA with Hibernate for the initial PostgreSQL persistence adapter:

- Flyway remains the only schema source of truth;
- JPA entities map the Flyway-owned tables, stay within `model/entity`, and may be used by
  feature services and repositories as defined by ADR 0006; they must not cross the API boundary;
- Hibernate runs with `ddl-auto=validate`, so it validates mappings but never creates or changes
  schema;
- feature services follow the transaction and repository boundary defined by ADR 0006;
- do not mix JPA and jOOQ in the same persistence path.

If real query requirements make JPA less suitable, evaluate a move to jOOQ in a dedicated ADR and
small migration PR. That decision will state the affected queries, test strategy, and whether the
old JPA adapter is replaced or kept at a separate bounded context.

## Consequences

The catalogue lookup is expressed as a concise Spring Data JPA query while retaining resource-path
and checksum validation. No API, authentication, progress, or schema behavior changed in this
decision; ADR 0007 separately simplifies that schema.

Because the database remains pre-baseline and disposable, the previous jOOQ build configuration
is removed rather than kept for compatibility. Recreate any existing local database volume after
the accompanying key/migration rewrite; do not use `flyway repair`.
