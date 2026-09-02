---
name: apply-clean-design
description: Apply Interview Roadmap's pragmatic Clean Code and Clean Architecture rules while implementing or refactoring production Java, TypeScript, React, or supporting executable code. Use whenever writing production code, choosing class or module boundaries, extracting abstractions, changing dependencies, or performing a maintainability refactor; skip documentation-only, content-only, and declarative-config-only edits unless they change executable design.
---

# Apply Clean Design

Implement the smallest readable design that preserves the approved behavior and keeps
product policy independent from delivery mechanisms.

## Workflow

1. Read `AGENTS.md`, the approved slice, relevant architecture, and surrounding code.
2. State the behavior, owner, side effects, and trust boundaries being changed.
3. Sketch source dependencies before adding types: controllers point to feature services, and
   database-backed services point to the smallest feature repository APIs they need. HTTP,
   browser APIs, and generated API types stay outside product orchestration.
4. Implement the simplest cohesive design. Add a boundary only for a real volatility,
   ownership, security, transaction, or testing need.
5. Run the clean-code and boundary passes below.
6. Add focused tests for observable behavior and the boundary most likely to fail.
7. Run the relevant formatter, static checks, tests, and build.

## Clean-code pass

- Make names express product intent and use one term consistently per concept.
- Keep each unit cohesive and at one abstraction level; extract named concepts rather
  than chasing an arbitrary number of lines or arguments.
- Expose side effects and desired state. Remove mode flags, temporal coupling, duplicated
  policy, swallowed errors, ambiguous nulls, and commented-out code.
- Validate input and translate external failures at the owning boundary.
- Retain comments only for rationale, constraints, or models code cannot express.

## Boundary pass

- A database-backed feature service may own `@Transactional`, use feature-owned Spring Data
  repositories, and work with JPA entities. Keep business orchestration in the service; keep
  HTTP, browser, and generated API types out, and never expose JPA entities as API models.
- Add a separate repository port or adapter only for a real alternate implementation or external
  boundary, such as the distinct classpath curriculum source.
- Keep feature ownership explicit; reject cycles and cross-feature repository access.
- Test business rules without a UI, web server, or database where practical; separately
  test adapters against their real contracts.
- Pass boundary-specific commands and results toward policy, not database rows or
  framework objects.

## SOLID pass

- **SRP:** confirm each unit has one cohesive responsibility and one primary reason to
  change. Keep policy, I/O, validation, and mapping separate only when they are distinct
  change axes.
- **OCP:** prefer extending a proven contract over editing many consumers, but introduce
  extension points only for a current or established variation.
- **LSP:** ensure every implementation honors the full contract, including failure,
  ordering, authorization, transaction, and nullability behavior.
- **ISP:** keep interfaces shaped around consumer needs; split broad contracts whose
  callers use unrelated subsets.
- **DIP:** make policy depend on feature-owned contracts and inject delivery or storage
  adapters at the composition root.

Treat SOLID as a design review lens, not a class-count target. A concrete class without an
interface is correct when no meaningful substitution boundary exists.

## Avoid ceremony

- Do not create an interface for every class, mirror every type with a DTO, or reproduce
  a four-circle folder diagram. Boundaries follow actual change pressure and risk.
- Prefer small local duplication to a speculative shared abstraction. Generalize only
  after the common concept and ownership are clear.
- Mock genuine boundaries, not the internal object graph.
- Do not bundle unrelated cleanup into a feature PR; record it as a follow-up.
- If approved architecture contradicts the dependency rule, stop and route the conflict
  through `$guard-architecture` before coding.

## Handoff

Report the behavior and boundary kept clean, abstractions deliberately added or avoided,
tests and checks run, any rule intentionally bent with rationale, and remaining debt.
