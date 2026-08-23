---
name: implement-platform
description: Implement and review Interview Roadmap platform work including GitHub Actions, dependency automation, Docker, Compose, Caddy, observability, backups, GHCR publishing, and VPS deployment. Use for CI/CD, infrastructure, runtime configuration, secrets, supply-chain, operational readiness, or dependency tooling; do not use to deploy or mutate production without explicit authorization.
---

# Implement Platform

## Workflow

1. Read `AGENTS.md`, infrastructure and engineering standards, and the approved slice.
2. Identify local, CI, and production effects; keep their configuration explicit and reproducible.
3. Apply least privilege, pinned versions or immutable digests, non-root containers, health checks, and private service networking.
4. Keep secrets out of Git, logs, frontend variables, and image layers. Commit only safe examples.
5. Build once, scan before publishing, deploy an explicit digest, and retain a tested rollback path.
6. Validate workflow syntax, Compose configuration, image builds, health checks, backup restore steps, and failure behavior as applicable.
7. Document operational prerequisites and costs that require a user decision.

## Handoff

Report environment impact, permissions, secrets required by name only, validation evidence, rollback procedure, operational risk, and manual steps.

Keep Docker Compose and one VPS as the default. Require an ADR before adding Kubernetes or another production platform.
