# Engineering Standards

This document defines the defaults for code, dependencies, review, CI, and
delivery. Exceptions require a short explanation in the relevant pull request.

## Version baseline

Baseline checked on 2026-08-23:

| Area | Project baseline |
| --- | --- |
| Java | Java 26, Temurin |
| Spring Boot | 4.1.1 |
| Spring Data JPA | managed by Spring Boot 4.1.1 |
| Gradle | 9.7.1 wrapper, Kotlin DSL |
| PostgreSQL | 18.6 |
| Node.js | Node 24 LTS |
| React | 19.2.8 |
| TypeScript | 6.0.3 temporarily |
| Vite | 8.2.2 |
| ESLint | 10.7.0, flat config |
| Prettier | 3.9.6 |

TypeScript 7 is intentionally deferred because the current `typescript-eslint` toolchain
does not yet support its compiler API. The migration will be a dedicated
dependency PR after official compatibility is available.

Versions are locked in Gradle files, the Gradle wrapper, `package.json`, and
`package-lock.json`. We do not use `latest`, dynamic `+` versions, or snapshots.

Useful primary references:

- [Java support roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)
- [Spring Boot system requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Spring Boot 4.1.1 release](https://spring.io/blog/2026/08/20/spring-boot-4-1-1-available-now/)
- [Gradle 9.7.1 release notes](https://docs.gradle.org/9.7.1/release-notes.html)
- [Node release schedule](https://nodejs.org/en/about/previous-releases)
- [React versions](https://react.dev/versions)
- [Vite supported releases](https://vite.dev/releases)
- [PostgreSQL version policy](https://www.postgresql.org/support/versioning/)

## Design principles

Clean Code, Clean Architecture, and SOLID are applied pragmatically across Java,
TypeScript, and React:

- **Single Responsibility Principle:** a unit owns one cohesive responsibility and one
  primary reason to change. Policy, transport, persistence, validation, and mapping are
  separated when they change independently.
- **Open/Closed Principle:** stable behavior is extended through an existing contract
  when a real variation exists. Speculative plugin points and unused abstractions are not
  introduced.
- **Liskov Substitution Principle:** every implementation preserves the complete contract,
  including outputs, ordering, validation, errors, authorization, and transaction behavior.
- **Interface Segregation Principle:** contracts are small and defined around consumer
  needs. A caller does not depend on unrelated methods or data.
- **Dependency Inversion Principle:** controllers depend on feature services, and feature services
  depend on the smallest repository APIs they need. Introduce a separate port only for a real
  alternate implementation or external boundary.

SOLID does not mean creating an interface for every class, duplicating models between
layers without a boundary, or designing for hypothetical implementations. The default is
the smallest cohesive design that supports current behavior and a demonstrated change axis.

## Java style

The source convention is the
[Google Java Style Guide](https://google.github.io/styleguide/javaguide.html).
Formatting is enforced by Spotless and `google-java-format`.

```text
./gradlew spotlessApply    Format locally
./gradlew spotlessCheck    Validate locally and in CI
```

Additional rules:

- Feature-first packages; no global controller/service/repository buckets.
- Constructor injection only; field injection is forbidden.
- Define explicitly constructed application beans in feature `config` classes. Keep controllers
  limited to routing, HTTP request handling, boundary conversion, and service invocation.
- Do not instantiate a dependency inline while creating another bean. Declare independently
  configured or reusable collaborators as their own beans and inject them into dependent beans;
  objects that are private implementation details with no independent lifecycle or configuration
  may still be constructed locally.
- Services own business orchestration and repository collaboration. Reusable business mappers and
  validators live under `service/mapper` and `service/validator`; controllers and repositories do
  not contain business validation or mapping policy.
- Lombok is not used initially; generated behavior stays explicit.
- Records are preferred for immutable DTOs and small value objects.
- Java production packages use JSpecify `@NullMarked` through `package-info.java`.
  References are non-null by default; a value that may be absent uses explicit
  `@Nullable` on the type usage. Spring's older `org.springframework.lang` nullness
  annotations are not used because Spring Framework 7 deprecates them in favor of JSpecify.
- `Optional` is limited to return values, not fields or parameters.
- `Instant` and UTC are used at boundaries and in persistence.
- One public top-level type per file.
- A mutating feature service owns its `@Transactional` boundary. Keep business orchestration out
  of Spring Data repository implementations.
- Spring Data JPA/Hibernate is the initial persistence access approach; it is not mixed with
  jOOQ. A later move to jOOQ requires a dedicated ADR and migration PR.
- Before the database baseline, initial Flyway migrations may be rewritten or consolidated
  with explicit owner approval. Development and test databases are disposable during this
  phase and must rebuild from empty; schema, seeds, resource checksums, tests, and
  documentation change atomically.
- The baseline begins at the earliest of an explicit owner decision, the first production
  deployment, or the first non-disposable shared database. Record the event, date, and
  deployed migration set in a short ADR.
- From that baseline, applied Flyway migrations are immutable. All changes use new forward
  migrations so existing data can upgrade safely.
- A pre-baseline rewrite is applied by destroying and recreating the disposable database or
  Docker volume using the backend README procedure. Never use `flyway repair` or manually
  edit Flyway schema history to bless a changed checksum.
- After the baseline, migration verification runs both the complete chain against an empty
  PostgreSQL database and an upgrade from the ADR-recorded deployed migration set with
  representative data. Verify transformed data and constraints after the upgrade. Recovery
  uses a forward fix or a tested backup restore.
- Flyway owns the schema; Hibernate is configured to validate mappings and must not generate or
  modify the schema.

## TypeScript and React style

Formatting uses a pinned Prettier version:

```json
{
  "singleQuote": true,
  "semi": true,
  "trailingComma": "all",
  "printWidth": 100
}
```

Linting uses ESLint flat config with:

- `@eslint/js` recommended rules
- `typescript-eslint` recommended type-checked and strict type-checked rules
- `eslint-plugin-react-hooks`
- `eslint-plugin-react-refresh`
- accessibility rules compatible with the selected ESLint version

TypeScript enables `strict`, `noUncheckedIndexedAccess`,
`exactOptionalPropertyTypes`, `noImplicitOverride`, and
`noFallthroughCasesInSwitch`.

Project rules:

- `any` is forbidden; untrusted boundaries start as `unknown` and are validated.
- Named exports by default.
- Files use `kebab-case`; components use `PascalCase`; hooks start with `use`.
- Raw `fetch` is limited to the shared API layer.
- Server state belongs to TanStack Query.
- Do not copy API responses into Context or another global store.
- Native semantic HTML is preferred over a UI primitive.
- Design tokens or approved utilities are used instead of arbitrary colors.
- Tests live near their feature; browser E2E tests live under `e2e/`.
- A new runtime dependency requires a justification in the PR description.
- Generated OpenAPI types are never edited manually.

## Commit and branch conventions

Branches are short-lived:

```text
docs/technical-blueprint
chore/backend-scaffold
feat/learning-hub
fix/progress-race
```

Commits and PR titles follow Conventional Commits where practical:

```text
docs: define technical blueprint
feat(frontend): add algorithms roadmap
feat(progress): persist completion state
fix(auth): reuse registered user account
```

## Pull request policy

- No direct push to `main`.
- One PR addresses one reason for change.
- Make each PR the smallest coherent, independently reviewable, mergeable, and
  verifiable outcome. There is no line-count target.
- Keep directly required tests, contracts, schema, generated files, and lockfiles with
  the behavior when separating them would leave a broken or misleading intermediate.
- Backend and frontend scaffolds are separate PRs.
- Database migrations are not hidden inside unrelated UI work.
- Refactoring and new behavior are separated when practical.
- Draft PRs open early for design feedback.
- Every PR explains why, what changed, how it was tested, API/DB/security impact,
  screenshots where relevant, and recovery approach (rollback or forward fix).
- The user performs the final squash merge after review and green checks.

Because the repository belongs to one GitHub account, branch protection should
not require one formal approval: GitHub does not allow the PR author to approve
their own PR. Instead, the ruleset requires passing checks, resolved review
conversations, linear history, and squash merge.

## How to review a PR

1. Open the PR and select **Files changed**.
2. Hover beside a line and click the blue `+`.
3. Write a question or use **Suggest change**.
4. Choose **Start a review** and continue through the diff.
5. Select **Review changes → Comment → Submit review**.
6. Tell the agent the PR number. The agent reads the comments, answers them,
   pushes focused fixes to the same branch, and reports what changed.
7. Re-check the new diff and resolve each conversation when satisfied.
8. When checks are green, use **Squash and merge** yourself.

Official GitHub references:

- [Reviewing proposed changes](https://docs.github.com/en/pull-requests/how-tos/review-pull-requests/reviewing-proposed-changes-in-a-pull-request)
- [Repository rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets)

## Pull request CI

The initial workflow runs three parallel required jobs.

### Backend

```text
Set up Java 26 Temurin
Set up Gradle with wrapper validation and caching
./gradlew --no-daemon spotlessCheck check bootJar
```

### Frontend

```text
Set up Node 24
npm ci
npm run format:check
npm run lint
npm run typecheck
npm run test -- --run
npm run build
```

### Repository

```text
Validate Markdown
Validate the OpenAPI document
docker compose config --quiet
```

Workflow defaults:

- `permissions: contents: read`
- Concurrency cancels superseded runs for the same PR branch.
- Third-party actions are pinned to full commit SHAs with version comments.
- Failure test reports are uploaded for diagnosis.
- CI validates formatting but never rewrites a contributor's branch.
- Markdown CI initially validates trailing whitespace and tabs. Broader Markdown rules are
  introduced only after the existing curriculum and documentation satisfy them.

## Dependency and security checks

After lockfiles exist:

- Weekly Dependabot updates for npm, Gradle, Docker, Compose, and GitHub Actions.
- Immediate security PRs; no automatic merge.
- Patch/minor updates may be grouped; major updates remain isolated.
- Gradle dependency locking and checksum/signature verification.
- OSV-Scanner for lockfiles.
- Trivy scans production images.
- Dependency submission after merge to `main`.

CodeQL and Dependency Review for a private repository are added only if the
GitHub account gains the required Code Security entitlement.

## Definition of done

A change is complete when:

- Its acceptance behavior is implemented.
- Relevant tests are added and passing.
- Formatting, linting, type checks, and builds pass.
- API, schema, security, and content impacts are documented.
- User-visible changes include screenshots or a short recording.
- No secret or generated artifact was accidentally committed.
- The PR is small enough to review confidently.
