---
name: guard-architecture
description: Guard Interview Roadmap system architecture and cross-layer contracts. Use for API or schema design, authentication and authorization changes, module boundaries, new runtime dependencies, content/release/progress invariants, infrastructure topology, or a proposal that reverses an architecture decision; do not use for isolated implementation details that preserve existing contracts.
---

# Guard Architecture

## Workflow

1. Read `AGENTS.md` and the relevant architecture, data model, API, frontend, and infrastructure documents.
2. State the invariant or boundary affected by the proposal.
3. Trace the change across browser, API, database, authorization, content versioning, operations, and rollback where applicable.
4. Check compatibility, concurrency, failure recovery, observability, testability, and migration safety.
5. Enforce feature boundaries: controllers depend on feature services; database-backed services
   may own Spring transactions and use feature repositories and JPA entities. Keep transport,
   browser, and generated API types outside business orchestration, and add separate ports only
   for real alternate implementations or external boundaries.
6. Prefer the simplest design that preserves the modular monolith and current sources
   of truth. Do not require a port, interface, or layer without a real boundary.
7. Require a short ADR when reversing a fixed decision or adding a major architectural commitment.

## Required output

Return:

- verdict: compatible, compatible with conditions, or decision required;
- affected invariants and components;
- required contract or documentation changes;
- failure modes and mitigations;
- migration and rollback implications;
- tests that prove the boundary;
- whether an ADR is required.

Do not introduce microservices, Redis, a message broker, Kubernetes, or duplicate state without evidence that the current architecture cannot meet the requirement.
