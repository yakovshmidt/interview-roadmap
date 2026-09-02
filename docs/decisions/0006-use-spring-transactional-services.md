# ADR 0006: Use Spring transactional feature services

## Status

Accepted before the database baseline. This supersedes the framework-free service and
mandatory persistence-port parts of ADR 0003.

## Context

The first identity write use case introduced a framework-free service, a repository port, a
PostgreSQL adapter, and a transactional delegate. For this single-process MVP, those layers
duplicated the same use case and made the transaction boundary harder to follow.

The project is maintained by one developer and currently has one persistence technology and no
second implementation of the identity use case.

## Decision

Use pragmatic Spring feature services for database-backed use cases:

- a feature service owns business orchestration and the `@Transactional` boundary;
- the service may depend directly on feature-owned Spring Data repositories and JPA entities;
- Spring Data repositories contain persistence operations, not business orchestration;
- JPA entities remain internal to the feature service and repository layers and never become API
  requests or responses;
- feature `config` classes construct services and other explicitly composed application beans;
- controllers own routing, transport request handling, boundary conversion, and service
  invocation only;
- reusable business mappers and validators belong to the service layer under `service/mapper` and
  `service/validator`;
- introduce a separate port, adapter, or transactional decorator only when a real second
  implementation or external boundary requires it.

This decision applies incrementally. Existing classpath-backed catalogue contracts remain useful
because they already have distinct classpath and PostgreSQL responsibilities.

## Consequences

Identity login now follows `controller/security adapter -> service -> Spring Data repository`.
The transaction boundary is visible on the use-case implementation, and duplicate delegation is
removed.

Services are coupled to Spring transactions and JPA, so persistence behavior is verified with
PostgreSQL Testcontainers rather than framework-free unit tests alone. No API, schema, stored
data, or deployment migration changes are required. Reverting the implementation and this ADR
restores the previous boundary.
