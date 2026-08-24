# Backend

Java 25 and Spring Boot backend for Interview Roadmap.

## Run locally

Create the local-only database values on first setup, start PostgreSQL, then run Spring
Boot. The first command preserves an existing `../.env` file:

```bash
test -f ../.env || cp ../.env.example ../.env
docker compose -f ../compose.yaml up -d --wait
set -a && source ../.env && set +a
DATABASE_URL="jdbc:postgresql://localhost:${POSTGRES_PORT}/${POSTGRES_DB}" \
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

jOOQ classes are generated into `build/generated-src/jooq/main` from the Flyway SQL before
Java compilation and are not committed. Data-only migrations are wrapped in
`[jooq ignore start]` and `[jooq ignore stop]` comments so the build-time schema parser reads
the complete migration chain without trying to execute seed data. Generate the types directly
when inspecting schema changes:

```bash
./gradlew jooqCodegen
```

If you already have a local PostgreSQL service using port 5432, set a different
`POSTGRES_PORT` value in `../.env`.

The health endpoint is available at `http://localhost:8080/actuator/health`.

## Quality checks

The integration tests require a Docker daemon because they start an isolated PostgreSQL
container through Testcontainers.

```bash
./gradlew spotlessCheck check bootJar
```

The backend now connects to PostgreSQL and applies the catalogue schema through Flyway.
Authentication and HTTP product APIs remain separate reviewable slices.
