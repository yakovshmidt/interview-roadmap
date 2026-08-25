---
name: implement-java-backend
description: Implement approved Interview Roadmap backend slices in Java, Spring Boot, PostgreSQL, Flyway, and Spring Data JPA. Use when changing Java application code, REST contracts, database migrations, authentication, authorization, releases, progress, quizzes, notifications, or backend tests; do not use before product acceptance criteria and architectural constraints are known.
---

# Implement Java Backend

## Workflow

1. Read `AGENTS.md`, the approved Product Slice Contract, and relevant backend, data, API, security, and engineering standards.
2. Inspect existing code and migrations before editing. Preserve unrelated user changes.
3. Use `$apply-clean-design` while implementing one vertical behavior in feature-first
   packages with explicit request, domain, and persistence types.
4. Keep Flyway as the schema source of truth and Spring Data JPA as the only persistence access
   path. Before
   the database baseline, rewrite an initial migration only with explicit owner approval
   and verify a clean rebuild from empty. The baseline begins at the earliest of an owner
   decision, first production deployment, or first non-disposable shared database and is
   recorded in an ADR. From that point, never edit an applied migration; add a forward
   migration instead. A pre-baseline rewrite requires destroying and recreating the
   disposable database/volume, never `flyway repair` or manual schema-history edits. Never
   edit generated source.
5. Enforce authorization and business invariants in Java and PostgreSQL; never rely on frontend hiding.
6. Make state-changing operations transactional, retry-safe where required, and explicit about desired state.
7. Add focused unit, real-PostgreSQL Testcontainers, security, and contract tests in
   proportion to risk. After the database baseline, migration evidence includes both an
   empty replay and an upgrade from the last recorded deployed set with representative data,
   followed by constraint and data validation.
8. Run formatting, tests, and build commands relevant to the changed files.

## Handoff

Report changed behavior, API/schema/security impact, migrations, commands run with results, remaining risks, and the independent review skills required.

Follow Google Java Style. Do not add jOOQ alongside Spring Data JPA, H2, Lombok, browser JWT
storage, or a new production dependency without an approved architectural reason.
