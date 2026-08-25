# ADR 0004: Add a local-only topic-content preview API

## Status

Accepted for the prototype transition.

## Context

The local frontend prototype has reviewed Arrays & Lists content, while the backend can now
resolve and validate one exact immutable content version. The next useful integration point is a
read endpoint that makes the same material observable through Java without building Google login,
track grants, release assignments, or progress first.

The endpoint includes authored reveal-answer quiz data. Exposing it publicly in production would
violate the paid-content and quiz-answer boundaries.

## Decision

Provide this endpoint only when the Spring `preview` profile is active:

```text
GET /api/v1/preview/tracks/{trackKey}/topics/{topicKey}/versions/{versionNumber}
```

It returns the article, ordered problems, reveal-answer quiz, outro, and resources for the exact
validated content version. An unknown version returns `404`.

The controller bean is profile-gated. It exists only for `preview & !production`, and the preview
profile binds the local server to `127.0.0.1`. Without `preview`, or with `production` also active,
the route is unavailable. The endpoint is for local review and frontend integration only; never
enable the profile in a deployed environment.

## Consequences

This creates a small HTTP boundary around the existing service and does not add authentication,
authorization, releases, progress persistence, quiz scoring, frontend switching, or deployment.

The later protected learner endpoint will be a separate slice. It must authorize account, track
grant, release assignment, and availability before selecting the immutable content version; it
must not reuse this preview route as a production access path.
