---
name: coordinate-engineering
description: Coordinate Interview Roadmap implementation as an engineering manager by routing an approved slice to the necessary roles, defining dependencies and quality gates, tracking risks, and keeping pull requests small. Use for implementation sequencing, multi-role coordination, status, blockers, release readiness, or deciding what happens next; do not use as a substitute for implementation or independent review.
---

# Coordinate Engineering

## Workflow

1. Read `AGENTS.md`, the Product Slice Contract, and the current implementation plan.
2. Confirm that user decisions needed for this slice are resolved. Stop and request direction only when a choice materially changes the result.
3. Select only the roles required by the routing matrix in `AGENTS.md`.
4. Order work by dependency and identify which tasks may safely run in parallel.
5. Define the smallest coherent PR with one purpose, owner skill, acceptance evidence,
   and recovery note. Split any independently valuable, mergeable, and verifiable
   outcome; keep directly required code, tests, and contracts together when separation
   fails the slice acceptance criteria or creates a broken or misleading intermediate.
6. Require an author to hand off raw evidence to an independent reviewer and quality verifier.
7. Report scope drift, unresolved risks, and the next decision without silently expanding the feature.

## Required output

Return a Delivery Brief containing:

- slice and current status;
- ordered PRs, each with one reason for change;
- boundary rationale for included and intentionally excluded scope;
- role assignment and mandatory gates for each PR;
- dependencies and parallel lanes;
- required verification evidence;
- risks, blockers, and user decisions;
- next concrete action.

Never approve your own implementation, merge a PR, deploy, or change external state unless the user explicitly authorizes that action.
