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

`GET /api/v1/learn/tracks` returns active granted tracks, or every active track for an
administrator. A response contains its active topic tree in sibling `position` order.

### Administrator

```text
GET  /api/v1/admin/users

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
    API->>DB: Create ACTIVE user, identity, and USER role
    API-->>Web: Redirect to public landing and set opaque session cookie
```

The callback validates the provider response and requires a verified email. Repeated login reuses
the same external identity.

## Administrator track grant

```mermaid
sequenceDiagram
    actor Admin
    participant Web as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    Admin->>Web: Grant Algorithms
    Web->>API: POST /admin/users/{id}/track-grants + CSRF
    API->>DB: Insert or reactivate unique user + track grant
```

A grant requires an active user, active administrator, and active track. Repeating an
already-active grant is safe.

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

## Learner progress migration

PostgreSQL now stores completion facts under ADR 0009. Authenticated progress endpoints and the
frontend migration remain separate delivery steps. Until those steps land, the current checkboxes
continue to use browser storage and do not yet synchronize with the new table.

The future mutation endpoint must derive `user_id` from the authenticated session, verify access to
the topic, and validate `checkpoint_key` against the current resource bundle. It must never accept
a learner identity supplied by the browser.
