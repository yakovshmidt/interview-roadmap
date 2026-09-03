# API and Interaction Flows

All application endpoints use the `/api/v1` prefix. The examples describe the
intended contract; the OpenAPI file will be introduced with the first backend
feature rather than written speculatively for every future endpoint.

## Initial endpoints

### Authentication and public data

```text
GET  /api/v1/public/tracks
GET  /api/v1/preview/tracks/{trackKey}/topics/{topicKey}/versions/{versionNumber}  (local profile only)
GET  /api/v1/auth/session
GET  /api/v1/auth/csrf
POST /api/v1/auth/logout

GET  /oauth2/authorization/google
GET  /login/oauth2/code/google
```

### Learner

```text
GET  /api/v1/learn/hub
GET  /api/v1/learn/tracks/{trackKey}
GET  /api/v1/learn/items/{assignmentItemId}
PUT  /api/v1/learn/items/{assignmentItemId}/completion
POST /api/v1/learn/items/{assignmentItemId}/quiz-attempts
GET  /api/v1/learn/items/{assignmentItemId}/quiz-attempts/latest
```

### Administrator

```text
GET  /api/v1/admin/access-requests?status=PENDING
POST /api/v1/admin/access-requests/{requestId}/approve
POST /api/v1/admin/access-requests/{requestId}/reject

GET    /api/v1/admin/users/{userId}
POST   /api/v1/admin/users/{userId}/track-grants
DELETE /api/v1/admin/users/{userId}/track-grants/{trackId}
GET    /api/v1/admin/users/{userId}/progress

GET  /api/v1/admin/tracks/{trackId}/releases
POST /api/v1/admin/releases
PUT  /api/v1/admin/releases/{releaseId}
PUT  /api/v1/admin/releases/{releaseId}/items
POST /api/v1/admin/releases/{releaseId}/publish

POST   /api/v1/admin/users/{userId}/release-assignments
PATCH  /api/v1/admin/release-assignments/{assignmentId}
DELETE /api/v1/admin/release-assignments/{assignmentId}
```

## Google signup

```mermaid
sequenceDiagram
    actor User
    participant Web as React
    participant API as Spring Boot
    participant Google
    participant DB as PostgreSQL
    participant Mail as Email worker
    actor Admin

    User->>Web: Continue with Google
    Web->>API: Open /oauth2/authorization/google
    API->>Google: OIDC authorization request
    Google-->>API: Verified callback
    API->>DB: Create PENDING user, identity, role, request, outbox event
    API-->>Web: 303 /pending + secure session cookie
    Mail->>DB: Read outbox event
    Mail-->>Admin: New access request notification
```

The callback validates signature, issuer, audience, `state`, `nonce`, and
`email_verified`. A repeated login reuses the same external identity and never
creates a duplicate pending request.

## Administrator approval

The first bodyless approval endpoint performs these steps in one transaction:

1. Verifies and locks the active administrator.
2. Locks the target user and pending access request.
3. Activates the user and marks the request approved with its resolver and time.
4. Writes an audit record containing the administrator and target user.

Repeating the same approval is safe. A conflicting decision returns `409`.

Track grants, release assignments, and notifications remain separate follow-up
operations, so approval does not implicitly expose a curriculum track.

## Manual release assignment

```json
{
  "releaseId": "algorithms-week-1-v1",
  "availableFrom": "2026-09-01T08:00:00Z"
}
```

The backend verifies that the learner is active, the release is published, and
the learner has an active grant for its track. Future assignments remain hidden
until `availableFrom`; no unlock cron is necessary.

## Completion checkbox

```mermaid
sequenceDiagram
    actor User
    participant Web as React + TanStack Query
    participant API as Spring Boot
    participant DB as PostgreSQL

    User->>Web: Check item
    Web->>Web: Optimistic cache update; disable checkbox
    Web->>API: PUT completion {completed: true}
    API->>DB: Verify access and idempotently upsert progress
    API->>DB: Calculate authoritative release and track progress
    API-->>Web: Item + releaseProgress + trackProgress
    Web->>Web: Confirm or roll back optimistic state
```

Example request:

```json
{
  "completed": true
}
```

The endpoint sets the desired value instead of toggling it. This makes retries
safe. Mutations for one checkbox are serialized so fast repeated clicks cannot
arrive out of order.

Progress is calculated by the backend and returned with the response. The
frontend does not recreate REQUIRED/RECOMMENDED/OPTIONAL business rules.

Example response:

```json
{
  "item": {
    "assignmentItemId": "item-id",
    "completed": true,
    "completedAt": "2026-09-01T10:14:31Z"
  },
  "releaseProgress": {
    "completedRequired": 5,
    "totalRequired": 9,
    "percentage": 56
  },
  "trackProgress": {
    "completedRequired": 8,
    "totalRequired": 22,
    "percentage": 36
  }
}
```

## Quiz submission

1. The frontend receives questions and options without correctness metadata.
2. It sends all answers with a unique `Idempotency-Key`.
3. The backend verifies that every question and option belongs to the assigned
   immutable quiz revision.
4. One transaction records the attempt and answers, calculates the score, and
   applies the configured completion rule.
5. The response includes the result, explanations, and updated progress.
6. Retrying the same idempotency key returns the original attempt.

Correct answers and explanations are never returned before submission.
