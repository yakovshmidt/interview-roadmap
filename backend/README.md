# Backend

Java 25 and Spring Boot backend for Interview Roadmap.

## Run locally

Create the local-only database values on first setup, start PostgreSQL, then run Spring
Boot. The first command preserves an existing `../.env` file:

```bash
test -f ../.env || cp ../.env.example ../.env
docker compose -f ../compose.yaml up -d --wait
./gradlew bootRun
```

Stop the local database when you are finished:

```bash
docker compose -f ../compose.yaml down
```

`postgres-data` persists between restarts. To intentionally remove local database data,
run `docker compose -f ../compose.yaml down --volumes`.

The application does not connect to PostgreSQL yet; this service is the local foundation
for the upcoming Flyway-backed catalogue import.

If you already have a local PostgreSQL service using port 5432, set a different
`POSTGRES_PORT` value in `../.env`.

## Run without the database

The current backend scaffold can still start without PostgreSQL:

```bash
./gradlew bootRun
```

The health endpoint is available at `http://localhost:8080/actuator/health`.

## Quality checks

```bash
./gradlew spotlessCheck check bootJar
```

The backend has no database connection, authentication, or HTTP product API yet. Those
remain separate reviewable slices.
