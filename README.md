# Interview Roadmap

Private learning platform for curated interview-preparation tracks.

## Initial scope

- Algorithms track with manually released learning materials and exercises
- Google sign-in and administrator approval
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

## Planning documents

- [Architecture overview](docs/architecture.md)
- [Product and navigation](docs/product-structure.md)
- [Algorithms content mapping](docs/content-plan.md)
- [Data model](docs/data-model.md)
- [API and interaction flows](docs/api-flows.md)
- [Implementation plan](docs/implementation-plan.md)
