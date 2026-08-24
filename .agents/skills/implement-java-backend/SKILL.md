---
name: implement-java-backend
description: Implement approved Interview Roadmap backend slices in Java, Spring Boot, PostgreSQL, Flyway, and jOOQ. Use when changing Java application code, REST contracts, database migrations, authentication, authorization, releases, progress, quizzes, notifications, or backend tests; do not use before product acceptance criteria and architectural constraints are known.
---

# Implement Java Backend

## Workflow

1. Read `AGENTS.md`, the approved Product Slice Contract, and relevant backend, data, API, security, and engineering standards.
2. Inspect existing code and migrations before editing. Preserve unrelated user changes.
3. Use `$apply-clean-design` while implementing one vertical behavior in feature-first
   packages with explicit request, domain, and persistence types.
4. Keep Flyway as the schema source of truth and jOOQ as the only SQL access path. Never edit an applied migration or generated source.
5. Enforce authorization and business invariants in Java and PostgreSQL; never rely on frontend hiding.
6. Make state-changing operations transactional, retry-safe where required, and explicit about desired state.
7. Add focused unit, real-PostgreSQL Testcontainers, security, and contract tests in proportion to risk.
8. Run formatting, tests, and build commands relevant to the changed files.

## Handoff

Report changed behavior, API/schema/security impact, migrations, commands run with results, remaining risks, and the independent review skills required.

Follow Google Java Style. Do not add JPA, H2, Lombok, browser JWT storage, or a new production dependency without an approved architectural reason.
