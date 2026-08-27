# Frontend

The current frontend is a local algorithms prototype built with React, TypeScript, and Vite.
Arrays & Lists content is read from the backend's local-only preview API; checklist progress is
still stored only in this browser.

## Run locally

Requirements: Node.js 22.13 or newer.

To run the complete stack with one command, follow the root README. For Vite development, start
the backend first using its [local run instructions](../backend/README.md), then run:

```bash
cd frontend
npm install
npm run dev
```

Then open the URL printed by Vite. Vite proxies `/api` requests to the loopback-only backend at
`http://127.0.0.1:8080`.

## Verify

```bash
npm run typecheck
npm run lint
npm test
npm run build
npm run format:check
```
