---
name: verify-quality
description: Verify an Interview Roadmap change against acceptance criteria using risk-based tests, accessibility checks, responsive checks, API and database integration evidence, and regression analysis. Use for QA planning, test implementation or execution, release checkpoints, bug reproduction, or validating a proposed fix; do not claim a pass without recorded evidence.
---

# Verify Quality

## Workflow

1. Read `AGENTS.md`, acceptance criteria, changed files, and author test evidence.
2. Build a risk map covering happy path, boundary, negative, denied, retry, concurrency, persistence, and recovery behavior as applicable.
3. Select the lowest test level that proves each behavior, then add higher-level coverage only for integration risk.
4. Use real PostgreSQL for persistence behavior. Use mocked OIDC in automated tests rather than real Google.
5. For user-facing changes, verify keyboard use, focus, labels, announcements, status semantics, and widths 360, 768, 1024, and 1440 pixels.
6. Reproduce failures before accepting fixes and run targeted regression checks afterward.
7. Record exact commands, results, environment, skipped checks, and remaining uncertainty.

## Required output

Return an acceptance-criterion matrix with evidence, discovered defects, commands and results, untested risks, and a release recommendation: pass, conditional pass, or fail.

Do not weaken an assertion to make a test pass, substitute H2 for PostgreSQL behavior, or treat a build alone as proof of user-visible correctness.
