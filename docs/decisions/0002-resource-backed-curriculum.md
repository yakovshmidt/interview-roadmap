# ADR 0002: Resource-backed curriculum before database delivery

## Status

Accepted for classpath curriculum storage. Versioning and publication consequences are superseded
by [ADR 0007](0007-simplify-track-topic-access.md).

## Context

Learning materials are authored Markdown plus ordered metadata: a Learning Track contains
topics, and each topic contains its article, ordered activities, and a quiz. The current
frontend prototype already presents the reviewed Arrays & Lists material, but it is not a
backend source of truth.

The production architecture needs PostgreSQL for access and catalogue metadata. It does not need a
database migration merely to begin reviewing authored curriculum.

## Decision

The backend classpath resources are the reviewed curriculum source for this transition:

- `curriculum/<track>/track.yaml` describes the ordered Learning Track;
- each topic directory, such as `arrays-and-lists/`, contains `material.yaml`, `article.md`, and
  optional `quiz.yaml`;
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

The curriculum can be reviewed as normal text files and remains independent of database text
storage. PostgreSQL owns indexed topic metadata, access relationships, resource paths, and
checksums; repository resources remain the content source of truth. Under ADR 0007, each topic
points to one current bundle. Corrections update that bundle for every eligible learner, and Git
history provides review and rollback.
