# ADR 0001: Frontend-only Algorithms prototype

- Status: Accepted
- Date: 2026-08-23

## Context

The production architecture includes Java, PostgreSQL, authentication, releases,
administration, and server-owned progress. Building those layers before validating the
learning experience would delay the first useful review.

The first checkpoint needs only enough behavior to open the application locally, inspect
the visual direction, follow the Algorithms outline, mark work complete, and try a quiz.

## Decision

Build a local Prototype 0 with these temporary boundaries:

- one React and TypeScript roadmap at `/`, built with Vite;
- one routed topic reader at `/algorithms/arrays-and-lists`; this local URL does not
  replace the access-controlled `/learn/...` production route design;
- for this prototype, a two-column curriculum-and-article layout replaces the production
  three-column reader, and the mobile curriculum dialog also contains the page outline;
- one active Arrays and Lists topic curated from the author Notion export;
- topic pages present theory, practice, quiz, then wrapping up and resources; this intentionally
  follows the owner-selected learning flow rather than the source page order;
- authored reading checkpoints, LeetCode links, and the existing four-question quiz;
- native checklist controls with roadmap and topic progress calculated in the browser;
- each quiz prompt reveals its authored answer and has a manual `Reviewed` checkbox;
- device-local completion in `localStorage`; quiz answers and attempt history are not kept;
- no authentication, production Java API, roles, administration, releases, payments, or
  deployment. ADR 0004 permits one profile-gated local Java preview endpoint during the
  transition; it is not an access-controlled production API.

The prototype is not an access-controlled or production content system. Only material
selected for this non-production local prototype is committed, and it must not be deployed
without an access decision. Stable content and item IDs are used so the UI can later move
to an API without changing learner-facing behavior.

## Consequences

- The roadmap and its first topic reader are immediately runnable and reviewable without
  external services.
- Progress is limited to one browser and can be reset or lost.
- Quiz feedback is a local self-check, not authoritative scoring or attempt history.
- Existing Java, PostgreSQL, authentication, and release decisions remain the target for
  a later production milestone; this ADR changes sequence, not that target architecture.
- Each later topic is added in a separate reviewed content PR rather than importing the
  full Notion archive at once.

## Exit condition

After the local learning experience is accepted, replace static fixtures and browser
progress incrementally with the Java/PostgreSQL read and completion slices. Supersede this
ADR before exposing paid content or accepting real users.
