---
name: review-pull-request
description: Perform an independent, evidence-based review of an Interview Roadmap pull request or local diff. Use when asked to review code, documentation, migrations, API changes, tests, or PR comments; prioritize defects and regressions with exact locations and concrete failure scenarios, and do not implement fixes unless separately requested.
---

# Review Pull Request

## Workflow

1. Read `AGENTS.md`, the PR description, base and head diff, acceptance criteria, and relevant architecture documents.
2. Review changed behavior and its callers, consumers, tests, migrations, security
   boundary, and recovery path (rollback or forward fix).
3. Validate each suspected issue from source evidence. Do not report speculative or stylistic noise.
4. Classify findings:
   - P0: immediate catastrophic or irreversible impact;
   - P1: likely security, data loss, or core-function failure;
   - P2: real defect affecting a supported scenario;
   - P3: contained maintainability or operability defect worth fixing now.
5. Attach every finding to the smallest useful file and line range and explain the triggering scenario.
6. Check that the PR has one purpose, adequate evidence, no hidden scope, and no
   unresolved architecture contradiction. If two outcomes can stand alone, propose the
   exact split; do not demand a split that leaves an untestable or broken intermediate.
7. Apply the `AGENTS.md` clean implementation rules to changed production code. Report
   concrete maintainability failures, not personal preferences or size quotas.

## Required output

Lead with findings in priority order. For each finding provide title, severity, location, failure scenario, and concrete fix direction. Then list open questions and a short residual-risk summary. If no actionable finding exists, say so and state what was not verified.

Remain independent from the author. Do not approve your own work, post GitHub comments, modify files, merge, or resolve conversations unless explicitly authorized.
