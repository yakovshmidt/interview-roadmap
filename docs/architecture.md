# Architecture

The product and frontend information architecture is described in
[`product-structure.md`](product-structure.md).

## Applications

The project starts as a monorepo containing two independently deployable
applications:

1. A React and TypeScript frontend built with Vite.
2. A Java and Spring Boot backend that owns all data and business rules.

PostgreSQL is the system of record. The browser communicates only with the Java
API; it never connects directly to the database.

## Initial domains

- Identity and access
- Learning tracks
- Content library
- Manual content releases
- Progress tracking
- Administrator operations
- Notifications

## Initial roles

- `ADMIN`: approves users, grants track access, and assigns releases.
- `USER`: consumes assigned content and records progress.

## Initial tracks

- Algorithms (active)
- Java Backend (placeholder)
- System Design (placeholder)
- Behavioral Interviews (placeholder)
- CV (placeholder)
- Object-Oriented Design (placeholder)
