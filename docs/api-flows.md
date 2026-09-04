# API and Interaction Flows

All application endpoints use `/api/v1`. The backend is authoritative for account status, roles,
track grants, track availability, and topic availability.

## Current and next endpoints

### Authentication

```text
GET  /api/v1/auth/session
GET  /api/v1/auth/csrf
POST /api/v1/auth/logout

GET  /oauth2/authorization/google
GET  /login/oauth2/code/google
```

### Public prototype

```text
GET /api/v1/public/tracks
GET /api/v1/preview/tracks/{trackKey}/topics/{topicKey}
```

The preview topic route exists only in the local profile and will be replaced by the protected
learner route.

### Learner

```text
GET /api/v1/learn/tracks
GET /api/v1/learn/tracks/{trackKey}/topics/{topicKey}
```

`GET /api/v1/learn/tracks` returns only active tracks granted to the current active user. A track
response contains its active topics in global `position` order. The topic endpoint returns the
current resource bundle only after checking the same track grant.

### Administrator

```text
GET  /api/v1/admin/users?status=PENDING
POST /api/v1/admin/users/{userId}/approve
POST /api/v1/admin/users/{userId}/reject

GET    /api/v1/admin/users/{userId}/track-grants
POST   /api/v1/admin/users/{userId}/track-grants
DELETE /api/v1/admin/users/{userId}/track-grants/{trackKey}
```

The request to create a grant is intentionally small:

```json
{
  "trackKey": "algorithms"
}
```

## Google signup

```mermaid
sequenceDiagram
    actor User
    participant Web as React
    participant API as Spring Boot
    participant Google
    participant DB as PostgreSQL
    User->>Web: Continue with Google
    Web->>API: Open /oauth2/authorization/google
    API->>Google: OIDC authorization request
    Google-->>API: Verified callback
    API->>DB: Create PENDING user, identity, and USER role
    API-->>Web: Redirect /pending and set opaque session cookie
```

The callback validates the provider response and requires a verified email. Repeated login reuses
the same external identity.

## Administrator approval and grant

Approval and track grant are separate commands:

```mermaid
sequenceDiagram
    actor Admin
    participant Web as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    Admin->>Web: Approve pending user
    Web->>API: POST /admin/users/{id}/approve + CSRF
    API->>DB: Set account ACTIVE and append audit event
    Admin->>Web: Grant Algorithms
    Web->>API: POST /admin/users/{id}/track-grants + CSRF
    API->>DB: Insert or reactivate unique user + track grant
```

Approval does not expose curriculum by itself. A grant requires an active user, active
administrator, and active track. Repeating an already-active grant is safe.

## Learner home and topic access

```mermaid
sequenceDiagram
    actor Learner
    participant Web as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    Learner->>Web: Open home
    Web->>API: GET /api/v1/learn/tracks
    API->>DB: Check ACTIVE account and select active grants
    API->>DB: Load active tracks and topics in position order
    API-->>Web: Only granted tracks and their topics
    Learner->>Web: Open topic
    Web->>API: GET protected topic
    API->>DB: Recheck account, grant, track, and topic
    API-->>Web: Current topic content or 404
```

An active learner with no grants receives an empty track list. A direct URL cannot bypass the
backend grant check.

## Prototype completion

Completion checkboxes remain in browser storage under ADR 0001. They are not authorization,
billing, scoring, or production learner-progress state. A future server-side progress model needs
a separate product slice and must reference stable topic item keys rather than a removed release
assignment.
