---
name: review-security
description: Review Interview Roadmap changes for authentication, authorization, session and CSRF handling, paid-content exposure, admin privilege, privacy, secrets, Markdown safety, dependency risk, auditability, and abuse cases. Use for auth, access, admin, user data, quizzes, content rendering, uploads, payments, dependencies, infrastructure, or security-sensitive PRs; do not perform offensive testing outside the authorized repository and local environments.
---

# Review Security

## Workflow

1. Read `AGENTS.md`, the change, trust boundaries, data model, API flows, and infrastructure impact.
2. Identify assets, actors, entry points, privilege transitions, sensitive data, and attacker-controlled input.
3. Check server-side account status, role, track grant, release assignment, availability, and ownership on every protected path.
4. Check OIDC validation, opaque session cookies, CSRF, logout, fixation, replay, idempotency, rate limits, and concurrent state changes where applicable.
5. Check that unreleased content, quiz correctness, secrets, tokens, personal data, and admin details are not serialized or logged.
6. Check Markdown and external links, SQL boundaries, dependency provenance, container privileges, backup confidentiality, and audit coverage.
7. Require a concrete exploit or failure scenario and proportional mitigation for every finding.

## Required output

Lead with P0-P3 findings containing location, threat scenario, impact, evidence, and remediation. Then list verified controls, untested surfaces, and residual risk.

Do not assume frontend route guards provide security. Do not disclose secrets or test real accounts and production systems without explicit authorization.
