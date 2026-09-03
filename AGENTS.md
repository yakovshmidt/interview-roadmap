# Interview Roadmap Agent Instructions

## Mission

Build Interview Roadmap as a secure, maintainable learning product through small
pull requests that the repository owner can understand and review.

## Sources of truth

Before changing behavior, read the relevant files:

- `docs/product-structure.md` for journeys and navigation;
- `docs/architecture.md` for system boundaries and fixed decisions;
- `docs/content-plan.md` for source-material and publication rules;
- `docs/frontend-architecture.md` and `docs/backend-architecture.md` for code
  boundaries;
- `docs/data-model.md` and `docs/api-flows.md` for persistence and contracts;
- `docs/infrastructure.md` for runtime and operations;
- `docs/engineering-standards.md` for style, review, and delivery;
- `docs/implementation-plan.md` for sequencing.

If a referenced document is not on the current branch, inspect open prerequisite
work or report the dependency. Do not invent a replacement decision.

## Non-negotiable working agreement

- Never push directly to `main`.
- Use one short-lived branch and one reason for change per pull request.
- Make each pull request the smallest coherent change that keeps the repository
  buildable and the changed behavior testable. Do not target a line count.
- Open a PR for owner review. Do not merge it unless the owner explicitly asks.
- Preserve existing user changes and never hide scope in generated output.
- Keep authorization, availability, progress, and scoring rules in Java and
  PostgreSQL; frontend guards are user experience only.
- ADR 0001 may keep non-authoritative checklist state in the local prototype browser.
  It is not access, scoring, or production learner-progress policy and must not be deployed.
- Add evidence proportional to risk: formatting, tests, builds, screenshots,
  migration checks, security checks, and recovery notes (rollback or forward fix).
- Before the database baseline, the owner may authorize rewriting or consolidating initial
  Flyway migrations. Treat affected local/test databases as disposable, rebuild them from
  empty, and keep seeds, checksums, tests, and docs atomic. The baseline starts at the
  earliest of an explicit owner decision, the first production deployment, or the first
  non-disposable shared database. Record that event in a short ADR. From the baseline,
  applied migrations are immutable and every schema change uses a new forward migration.
  A pre-baseline rewrite destroys and recreates the disposable database/volume; never use
  `flyway repair` or edit schema history to accept changed migrations. After the baseline,
  verify both a clean replay and an upgrade from the last recorded deployed migration set
  with representative data. Recovery is a forward fix or tested backup restore.
- Do not let an author approve their own work. Use an independent review pass.

## Pull request boundary

A pull request has one outcome that is independently reviewable, mergeable, and
verifiable, with rollback or forward recovery documented. Keep the implementation,
directly required tests, and required schema, contract, or generated output together
when separating them would create a broken or misleading intermediate state.

Split a change when either outcome can be reviewed, merged, and verified on its own.
Do not combine a feature with cleanup, broad formatting, dependency upgrades, content
batches, generated-output churn, or speculative abstractions unless they are directly
required for the outcome. If two independent outcome-based PR titles joined by “and”
describe the diff, split it.

Do not split an atomic cross-layer behavior merely to reduce the diff. Extract a
prerequisite first only when it is independently useful and leaves `main` healthy. Keep
PR descriptions laconic: why, what changed, proof, and risk plus recovery.

## Efficient execution

Keep agent work proportional to the change so review remains useful and execution
does not waste time or context:

- Use one independent reviewer agent by default. That pass may perform both
  `$review-pull-request` and `$verify-quality` when both are required. Add a separate
  security reviewer for auth, authorization, personal data, payments, secrets,
  dependencies, or deployment. Add a separate quality/accessibility reviewer for
  substantial user-interface changes. Use all three only for large or high-risk
  changes. This controls reviewer-agent count; it does not waive any skill or quality
  gate required by Role routing.
- Run focused tests while implementing and the full applicable quality gate once
  before handoff. Repeat only checks affected by review fixes, followed by one final
  full gate when risk warrants it.
- Request review after the coherent implementation is ready. Consolidate findings
  into one fix pass and one final re-review instead of reviewing every intermediate
  commit.
- Inspect the changed surface first: use targeted search, the diff from `main`, and
  directly related contracts and tests. Do not repeatedly reread unrelated files.
- Keep progress updates concrete and short: completed result, current action, and
  blocker if one exists. Do not repeat detailed explanations unless the owner asks.
- Keep handoffs and PR summaries concise while preserving the mandatory evidence
  required below.

## Clean implementation rules

These rules adapt Clean Code and Clean Architecture to this modular monolith:

- Use intention-revealing names from the product domain and one term per concept.
- Keep functions, classes, components, and modules cohesive and at one abstraction
  level. Extract named concepts, not code that merely crosses a size threshold.
- Make side effects, state transitions, authorization, time, failures, and transaction
  boundaries explicit. Do not hide behavior behind mode flags or call order.
- Point source dependencies toward feature services. Database-backed services may use Spring
  transactions, feature-owned Spring Data repositories, and JPA entities directly; they do not
  import HTTP, browser, or generated API types. Add separate ports only for real alternate
  implementations or external boundaries.
- Define explicitly constructed application beans in feature `config` packages. Controllers own
  routing, transport request handling, and transport-to-service conversion only; they delegate
  use cases to services and contain no business decisions.
- Do not instantiate a dependency inline while creating another bean. Declare independently
  configured or reusable collaborators as their own beans and inject them into dependent beans;
  objects that are private implementation details with no independent lifecycle or configuration
  may still be constructed locally.
- Services own business orchestration and communicate with feature repositories. Put reusable
  business mappers and validators under the feature service layer (`service/mapper` and
  `service/validator`), not in controllers or repositories.
- Keep JPA table mappings in `model/entity`; entities may be used by feature services and
  repositories but never as controller requests or API responses.
- Let feature modules own their use cases and data access. Prohibit dependency cycles,
  cross-feature repository access, and catch-all shared or admin modules.
- Test observable behavior and important boundaries so refactoring preserves contracts.
- Prefer the simplest design that meets the slice. Add an interface, DTO, layer, or
  abstraction only for a real boundary, variation, or established shared concept.
- Keep directly required refactoring in the slice and move unrelated cleanup elsewhere.
  Clean design is not permission to expand PR scope.

Apply SOLID proportionally to the change:

- **Single Responsibility:** each class, component, or module owns one cohesive reason
  to change. Separate policy, validation, mapping, persistence, and transport when they
  vary independently.
- **Open/Closed:** extend behavior through an existing stable boundary when a real
  variation exists; do not add speculative extension points.
- **Liskov Substitution:** every implementation preserves its contract, including
  validation, ordering, failure, security, and transaction semantics.
- **Interface Segregation:** contracts are small and consumer-oriented; callers do not
  depend on methods or data they do not use.
- **Dependency Inversion:** product policy depends on feature-owned contracts, while
  framework, classpath, database, HTTP, and browser adapters implement those contracts.

SOLID does not require an interface for every class, one file per abstraction layer, or
premature generalization. Prefer the smallest design that makes the current boundary clear.

If an approved architecture document contradicts these rules, stop and route the
decision through `$guard-architecture` before implementation.

## Role routing

The repository skills are role contracts. Invoke only the roles required by the
change.

| Change | Required skills |
| --- | --- |
| New or changed product behavior | `$shape-product-slice`, then `$coordinate-engineering` |
| Any production code or refactor | `$apply-clean-design` with the relevant implementer |
| New or changed learner/admin screen | `$design-learning-experience`, `$implement-react-frontend`, `$verify-quality` |
| Java, API, schema, progress, auth, or quiz behavior | `$implement-java-backend`, `$verify-quality` |
| Cross-layer contract, major dependency, or fixed decision | `$guard-architecture` |
| CI, containers, deployment, backups, or runtime config | `$implement-platform`, `$verify-quality` |
| Notion import or learner content | `$curate-learning-content`, `$verify-quality` |
| Auth, access, admin, personal data, paid content, secrets, dependencies, or deployment | `$review-security` |
| Every pull request | `$review-pull-request` by an independent pass |

A small change may use one Codex instance for several author roles, but its
review must use a fresh pass or subagent that did not author the diff.
`$apply-clean-design` is performed by the implementer, not as an extra approval gate.

## Delivery lifecycle

1. Shape the product slice and resolve material user choices.
2. Coordinate the smallest ordered PR or PRs and select mandatory gates.
3. Guard architecture before implementation when a contract or invariant moves.
4. Design user-facing behavior before writing a screen.
5. Implement only the approved slice and use `$apply-clean-design` for production code.
6. Verify acceptance criteria and record raw evidence.
7. Run independent code review and conditional security review.
8. Address findings on the same branch and repeat affected checks.
9. Hand the green PR to the owner for final review and squash merge.

Do not run every role ceremonially for a typo or isolated documentation fix.
Apply product and architecture roles when the change actually alters a decision.

## Mandatory handoff

Every author role must report:

- scope completed and intentionally omitted;
- files or contracts changed;
- tests and commands run with exact results;
- screenshots or interaction evidence for user-visible work;
- security, schema, API, content, and operational impact;
- assumptions, unresolved risks, and recommended next role.

Every reviewer must lead with actionable P0–P3 findings tied to exact locations
and concrete failure scenarios. If there are no findings, state which surfaces
were inspected and what remains unverified.

## Stack boundaries

- Backend: Java, Spring Boot, Gradle Kotlin DSL, PostgreSQL, Flyway, and Spring Data JPA.
- Frontend: React, TypeScript, Vite, React Router, and TanStack Query.
- Production: Docker Compose on one VPS behind Caddy.
- Content: reviewed, versioned author material imported as drafts before
  publication or assignment.

Do not add H2, browser-stored JWTs, Redis, message brokers, microservices, Kubernetes, or
jOOQ alongside Spring Data JPA without an approved architecture decision.
