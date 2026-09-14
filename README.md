# Blueprint

Community landing and private learning platform for curated interview-preparation tracks.

## Initial scope

- Algorithms track with manually curated learning materials and exercises
- Google or local credential sign-in with administrator-managed track access
- User progress through articles, tasks, and quizzes
- Placeholder tracks for Java Backend, System Design, Behavioral Interviews,
  CV, and Object-Oriented Design

## Repository layout

```text
backend/   Java API and business logic
frontend/  React, TypeScript, and Vite application
infra/     Local and production infrastructure
docs/      Product and architecture documentation
```

The first version is intentionally structured as a modular monolith: one Java
backend, one PostgreSQL database, and one independently built frontend.

## Run locally with Docker

```bash
test -f .env || cp .env.example .env
docker compose up --build --wait
```

Open `http://127.0.0.1:5173`. The backend health endpoint is available at
`http://127.0.0.1:8080/actuator/health`.

Use the same hostname for `FRONTEND_BASE_URL`, the browser URL, and the Google OAuth redirect URI.
Do not mix `localhost` and `127.0.0.1`: session cookies are host-specific.
For the default local ports, register this authorized redirect URI in Google Cloud:

```text
http://127.0.0.1:5173/login/oauth2/code/google
```

Set `ADMINISTRATOR_EMAILS` in `.env` to the comma-separated verified Google emails allowed to
bootstrap administrators. On the next Google login, a new allowlisted account becomes active with
the `ADMIN` role; an existing active account is promoted. Suspended accounts are never promoted.

If a default port is already in use, change `POSTGRES_PORT`, `BACKEND_PORT`, or
`FRONTEND_PORT` in `.env` before starting the stack, and substitute the configured
frontend or backend port in the URLs above.

### Use the local admin API

After signing in with an administrator account, open
`http://127.0.0.1:8080/swagger-ui/index.html`. The Swagger UI is enabled only
with the `local` Spring profile.

To call `POST` endpoints without disabling CSRF protection:

1. Execute `GET /api/v1/auth/csrf`.
2. Copy the returned `token` value.
3. Select **Authorize** and paste it into `csrfToken`.
4. Execute the track grant or revoke endpoint. The existing `SESSION` cookie is sent automatically
   by the browser.

Stop the stack with `docker compose down`. PostgreSQL data remains in the named volume.

## Planning documents

- [Architecture overview](docs/architecture.md)
- [Product and navigation](docs/product-structure.md)
- [Algorithms content mapping](docs/content-plan.md)
- [Data model](docs/data-model.md)
- [API and interaction flows](docs/api-flows.md)
- [Implementation plan](docs/implementation-plan.md)
- [Curriculum authoring guide](docs/curriculum-authoring.md)
