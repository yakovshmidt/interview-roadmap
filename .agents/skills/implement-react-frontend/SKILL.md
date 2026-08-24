---
name: implement-react-frontend
description: Implement approved Interview Roadmap frontend slices with React, TypeScript, Vite, React Router, TanStack Query, generated OpenAPI types, and accessible semantic HTML. Use for learner or admin pages, navigation, API integration, responsive behavior, progress interactions, quizzes, and frontend tests; do not use to decide backend authorization or product scope.
---

# Implement React Frontend

## Workflow

1. Read `AGENTS.md`, the approved Product Slice Contract, UX specification, API contract, and frontend standards.
2. Inspect routes, query keys, generated API types, design tokens, and existing feature boundaries before editing.
3. Use `$apply-clean-design` while composing route pages from feature modules and shared
   primitives. Keep server state in TanStack Query and durable selection in the URL.
4. Use semantic HTML, visible focus, labelled controls, inline mutation errors, and accessible status text.
5. Implement loading, empty, denied, unavailable, error, success, and responsive states required by the slice.
6. Treat optimistic updates as provisional; send desired state and reconcile or roll back from the authoritative API response.
7. Add behavior tests with Vitest, Testing Library, and MSW; add Playwright and accessibility coverage for critical journeys.
8. Run format, lint, typecheck, tests, and build commands relevant to the change.

## Handoff

Report routes and states changed, API assumptions, accessibility and responsive evidence, commands run with results, screenshots when relevant, and remaining risks.

Do not reproduce backend access rules, expose unreleased content in fixtures or Markdown, introduce global state by default, or add arbitrary styling outside approved tokens.
