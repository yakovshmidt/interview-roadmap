# Infrastructure

## Environments

The project starts with three environment shapes:

```text
Local       Docker Compose for PostgreSQL, Spring Boot, and Vite; IDE runs remain available
CI          Ephemeral PostgreSQL through Testcontainers; no shared environment
Production  Docker Compose on one VPS behind Caddy
```

A persistent staging environment is deferred until production usage justifies
its cost. Preview behavior is covered by automated tests and locally runnable
containers in the meantime.

## Local development

```text
Browser
├── http://127.0.0.1:5173        Vite
│   ├── /api/*                   proxied to Spring Boot
│   ├── /oauth2/*                proxied to Spring Boot
│   └── /login/oauth2/*          proxied to Spring Boot
├── http://localhost:8080        Spring Boot
└── PostgreSQL                   Docker network / explicit localhost dev port
```

The local Compose file starts PostgreSQL, Spring Boot, and Vite with one command. Host ports bind
only to loopback. Developers can still start only PostgreSQL and run the applications from IntelliJ
and Vite for a faster edit cycle.

## Production topology

```text
Internet
   ↓
Caddy :80/:443
   ├── static React application
   └── /api, /oauth2, /login/oauth2 → Spring Boot
                                    ↓
                                PostgreSQL
```

Only Caddy publishes host ports. The API and database communicate on a private
Docker network. Caddy owns HTTPS certificates and SPA fallback routing.

Actuator health and metrics remain on the private API listener. The future Caddy configuration must
not expose `/actuator/**`; Actuator discovery and metrics also require an active administrator
session.

Production Compose services:

```text
web       Caddy plus the built React assets
api       Spring Boot runtime image
postgres  PostgreSQL with a persistent volume
backup    Scheduled, encrypted PostgreSQL backups
```

## Container principles

- Multi-stage builds.
- Java build stage uses a JDK; runtime uses a smaller JRE image.
- Frontend build stage uses the pinned Node LTS version; runtime uses Caddy.
- Application processes run as non-root users.
- Health checks are explicit.
- PostgreSQL never publishes a production host port.
- Read-only filesystems and dropped Linux capabilities are used where the
  runtime permits them.
- Image tags use the Git commit SHA; production never deploys `latest`.
- Images are built once, scanned, and pushed to GitHub Container Registry.

## Secrets

The repository contains `.env.example` with names and safe example values only.
Production secrets are stored on the VPS with restrictive file permissions and
provided to Compose at runtime.

The local HTTP profile uses the container default non-secure session cookie. The
`production` Spring profile always sets the session cookie to `Secure`; all profiles set
`HttpOnly` and `SameSite=Lax`, and forwarded headers are interpreted behind the trusted proxy.

Initial secrets include:

- PostgreSQL credentials
- Google OAuth client ID and secret
- Session encryption/signing secrets if required by the selected session setup
- Administrator email allowlist
- Email provider credentials
- GHCR pull credentials

Secrets never appear in frontend build variables, logs, GitHub PR output, or
container image layers.

## Backups

- Automated PostgreSQL backup at least daily.
- Encrypted copy stored outside the VPS.
- Retention policy with multiple daily and weekly restore points.
- Restore procedure tested before accepting paying users.
- Deployment does not count as a backup.
- A database migration that may rewrite data requires a fresh backup and an
  explicit rollback note in its PR.

## Initial observability

The first operational slice deliberately avoids a separate dashboard stack:

- Spring Boot records request count, status, total time, and maximum latency under
  `http.server.requests`.
- `X-Request-ID` connects an HTTP response to server error and Google-login events.
- Local logs are read with `docker compose logs backend`; production logs are ECS JSON on stdout.
- No request body, query string, cookie, Google token, authorization code, email address, or Google
  subject is logged.

The Actuator metric values are cumulative for the lifetime of one backend process. Request rate is
the change in `COUNT` divided by elapsed time; average latency is `TOTAL_TIME / COUNT`; `MAX` is the
largest latency observed in the current window. Status and normalized URI tags isolate errors and
individual endpoints.

Prometheus, Grafana, Loki, log shipping, retention, and alerting are deferred until traffic or an
operational target justifies their storage and maintenance cost. Adding Prometheus later requires a
private scrape path with machine authentication; the administrator session endpoint is for
diagnosis, not production scraping.

## CI container flow

Pull requests build production images but do not push or deploy them. After a
squash merge to `main`:

1. GitHub Actions builds the web and API images.
2. Dependency and image scans run.
3. Images are pushed to GHCR with commit-SHA tags and recorded digests.
4. A software bill of materials is retained with the workflow output.

## Production deployment

Deployment is intentionally manual at first:

1. Start a `workflow_dispatch` deployment with a specific commit SHA/digest.
2. GitHub Actions connects over SSH as a dedicated deploy user.
3. The VPS pulls the exact image digests.
4. `docker compose up -d --wait` applies the release.
5. An external health check verifies the site and API.
6. Failure restores the previous image digests.
7. Workflow concurrency allows only one production deployment at a time.

The deploy key has only the permissions needed by the deployment script. The
SSH host key is pinned. We use the operating system's `ssh` client rather than a
third-party SSH action.

## Kubernetes

Kubernetes is not part of the MVP and no speculative manifests are maintained.
It becomes a candidate only when the application requires multiple hosts,
independent scaling, automated rescheduling, or stronger availability than a
single VPS can provide.

If that point arrives, Kubernetes configuration will live under
`infra/kubernetes/` or a dedicated deployment repository after a written
architecture decision. Docker images and health checks created for Compose will
remain reusable.
