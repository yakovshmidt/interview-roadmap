# Backend

Java 25 and Spring Boot backend for Interview Roadmap.

## Run locally

To run PostgreSQL, backend, and frontend together, follow the root README. For IDE development,
start only PostgreSQL and then run Spring Boot. The first command preserves an existing `../.env`
file:

```bash
test -f ../.env || cp ../.env.example ../.env
docker compose -f ../compose.yaml up -d --wait postgres
set -a && source ../.env && set +a
SPRING_PROFILES_ACTIVE=local DATABASE_URL="jdbc:postgresql://localhost:${POSTGRES_PORT}/${POSTGRES_DB}" \
  DATABASE_USERNAME="$POSTGRES_USER" DATABASE_PASSWORD="$POSTGRES_PASSWORD" \
  ./gradlew bootRun
```

Stop the local database when you are finished:

```bash
docker compose -f ../compose.yaml down
```

`postgres-data` persists between restarts. Flyway applies the checked-in schema migrations
and the draft Algorithms catalogue reference when Spring Boot starts. To intentionally
remove local database data, run
`docker compose -f ../compose.yaml down --volumes`.

Before the production/shared database baseline, use that full volume reset after an
owner-approved migration rewrite. Do not use `flyway repair` or edit Flyway schema history;
those operations can hide a schema that no longer matches the rewritten migration chain.

Flyway owns the schema. Spring Data JPA maps the checked-in entities to that schema, and Hibernate
validates the mapping at startup without creating or changing database tables.

If you already have a local PostgreSQL service using port 5432, set a different
`POSTGRES_PORT` value in `../.env`.

The health endpoint is available at `http://localhost:8080/actuator/health`.

With the local-only `local` profile, the reviewed Arrays & Lists content is available at:

```text
http://localhost:8080/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/1
```

This route deliberately does not exist without the `local` profile. That profile binds the local
server to `127.0.0.1`, and the route is also disabled when the `production` profile is active. Do
not enable it in a deployed environment: it returns local self-check quiz answers and does not
enforce access.

## Quality checks

The integration tests require a Docker daemon because they start an isolated PostgreSQL
container through Testcontainers.

```bash
./gradlew spotlessCheck check bootJar
```

The backend now connects to PostgreSQL and applies the catalogue schema through Flyway.
Authentication and HTTP product APIs remain separate reviewable slices.
