# ADR 0002: Resource-backed curriculum before database delivery

## Status

Accepted for the first backend curriculum slice.

## Context

Learning materials are authored Markdown plus ordered metadata: a Learning Track contains
topics, and each topic contains its article, ordered activities, and a quiz. The current
frontend prototype already presents the reviewed Arrays & Lists material, but it is not a
backend source of truth.

The production architecture will need PostgreSQL for access, release rules, and learner
progress. It does not need a database migration merely to begin reviewing and versioning
the authored curriculum.

## Decision

The backend classpath resources are the reviewed curriculum source for this transition:

- `curriculum/<track>/track.yaml` describes the ordered Learning Track;
- each material version directory, such as `arrays-and-lists/v1/`, contains `material.yaml`,
  `article.md`, and `quiz.yaml`;
- a material's activities and resources are independently ordered metadata records,
  including external problems and manually-completable links;
- article text stays in Markdown resources, while metadata carries stable identifiers,
  ordering, type, external URLs, and `REQUIRED` or `OPTIONAL` requirement;
- the content composition is theory, activities, quiz, wrapping up, then resources; the
  quiz uses authored reveal-answer prompts and follows the activities.

This PR adds only the reviewed Arrays & Lists topic. It does not add a resource parser,
an API, database tables, authentication, releases, or progress persistence. The frontend
fixture stays in place temporarily; it is not switched to these resources in this PR.

The four Arrays & Lists extra-resource links are intentionally represented as optional,
manually-completable resources. This records the owner's next-product model; it does not
change the current frontend prototype, where those links are not checkpoints.

## Consequences

The curriculum can be reviewed as normal text files and remains independent of a database
schema. A later small backend PR will read these resources. A subsequent database PR will
introduce a published catalogue that pins each revision's immutable resource path and
checksum. Long article bodies are not duplicated in PostgreSQL by default; PostgreSQL owns
user-facing state plus indexed curriculum metadata and resource references, while the
repository resources remain the content source of truth.

Published resource bundles are immutable: a correction creates `v2` rather than modifying
`v1`, and every deploy compatible with a published revision must package its referenced
bundle. The stored checksum currently validates the versioned `material.yaml` manifest;
the versioned directory and code review protect its referenced article, quiz, and outro
files. A later content-runtime slice may add a deterministic whole-bundle digest if it
needs per-file runtime integrity validation. Recovery is to deploy an artifact containing
the referenced bundle; a missing or mismatched manifest is unavailable rather than silently
substituted with newer content.
