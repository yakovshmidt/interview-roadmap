# Backend

Java 25 and Spring Boot backend for Interview Roadmap.

## Run locally

```bash
./gradlew bootRun
```

The health endpoint is available at `http://localhost:8080/actuator/health`.

## Quality checks

```bash
./gradlew spotlessCheck check bootJar
```

The first backend PR intentionally contains no database, authentication, curriculum
resources, or HTTP product API. Those are introduced as separate reviewable slices.
