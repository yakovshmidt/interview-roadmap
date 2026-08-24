# Frontend

The current frontend is a local, frontend-only algorithms prototype built with React,
TypeScript, and Vite. Its temporary scope is recorded in
[`ADR 0001`](../docs/decisions/0001-frontend-only-algorithms-prototype.md).

## Run locally

Requirements: Node.js 22.13 or newer.

```bash
npm install
npm run dev
```

Then open the URL printed by Vite. Checklist progress is stored only in this browser.

## Verify

```bash
npm run typecheck
npm run lint
npm test
npm run build
npm run format:check
```
