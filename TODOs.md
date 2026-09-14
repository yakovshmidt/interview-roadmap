# Upcoming features

This file is the working product backlog for Interview Roadmap. Items are ordered by the value they
add to the current product, not by a delivery commitment.

## Next: Blueprint and grant-based roadmap

- [x] Replace the public catalogue home with the Blueprint landing.
- [x] Move granted learning content to `Preparation Track`.
- [x] Register Google users as active basic accounts without an approval step.
- [x] Simplify the administrator page to user discovery and track grants.
- [x] Let administrators preview every active track without grants.
- [x] Move Algorithms foundations into its hierarchical topic tree.
- [x] Store each learner's configurable acyclic roadmap graph in PostgreSQL.
- [x] Let administrators connect granted tracks into sequential and parallel roadmap branches.
- [x] Let administrators freely arrange roadmap cards, draw arrows, and persist the canvas layout.
- [x] Reject cycles and multi-track roadmaps without exactly one start and one end.
- [x] Let administrators configure their own included tracks and roadmap graph.

## Next: finish the Algorithms learning experience

- [ ] Move the remaining article links into structured resources where learners should be able to mark them complete.
- [ ] Add structured quizzes to topics that have quiz material in the curriculum.
- [ ] Review every imported article for heading hierarchy, formatting, links, and source attribution.
- [ ] Replace the remaining **Coming soon** algorithm topic placeholders with reviewed content.
- [x] Add a clear topic-completion state and next-topic recommendation on the roadmap.
- [ ] Improve the progress experience: distinguish required, recommended, and optional work consistently.

## Product foundations

- [x] Add Google sign-in that creates an active basic account.
- [x] Persist authenticated sessions in PostgreSQL.
- [x] Expose session, logout, and CSRF endpoints.
- [x] Validate local-registration password confirmation in both the browser and backend.
- [ ] Before production, use a dedicated ADR and security review to evaluate short-lived JWT access tokens with rotating, hashed, and revocable refresh tokens; keep server-side sessions unless the alternative demonstrates a concrete benefit.
- [x] Replace the initial approval flow with grant-only curriculum access.
- [x] Decide to persist completed topic checkpoints on the server.
- [x] Add authenticated progress endpoints with access and authored-checkpoint validation.
- [x] Replace browser-only learner completion with the progress API; keep local storage only for public previews.
- [ ] Add basic learner and administrator audit trails for access changes.
- [ ] Change catalog and identity folders to gradle submodules

## More interview tracks

- [ ] Define the shared content model for Java Backend, System Design, Behavioral Interview, CV, and Object-Oriented Design.
- [ ] Add a Java Backend track with its first reviewed topics.
- [ ] Add System Design material and diagram-friendly learning blocks.
- [ ] Add Behavioral Interview preparation, reflection prompts, and practice templates.
- [ ] Add CV review guidance and checklists.
- [ ] Add Object-Oriented Design after the shared learning flow is validated.

## Quality and operations

- [ ] Add GitHub Actions checks for backend formatting, tests, frontend lint/typecheck/tests/build, and Docker build.
- [ ] Run database-backed integration tests in CI using PostgreSQL/Testcontainers.
- [ ] Add automated accessibility checks for key learner flows.
- [ ] Gradually expand Markdown linting beyond the initial whitespace baseline as existing content is reviewed.
- [ ] Add generated API types and a CI freshness check when frontend API generation is introduced.
- [ ] Add error monitoring, structured logs, and backup/recovery documentation before inviting paid users.
- [ ] Before adding suspension or role mutation, make authorization reads participate in the optimistic-version protocol.
- [ ] Define production deployment, secrets management, database backups, and rollback procedures.
- [ ] Review bundle size and introduce route-level code splitting if the reader grows materially.

## Explicitly out of scope for the first paid MVP

- [ ] Payments and subscription billing
- [ ] Automated grading of LeetCode solutions
- [ ] Historical quiz attempt analytics
- [ ] Social features, leaderboards, or public profiles
- [ ] Kubernetes deployment
