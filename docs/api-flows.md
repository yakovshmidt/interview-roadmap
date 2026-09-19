# API and Interaction Flows

All application endpoints use `/api/v1`. The backend is authoritative for account status, roles,
track grants, track availability, and topic availability.

## Current and next endpoints

### Authentication

```text
GET  /api/v1/auth/session
GET  /api/v1/auth/csrf
POST /api/v1/auth/registrations
POST /api/v1/auth/login
POST /api/v1/auth/logout

GET  /oauth2/authorization/google
GET  /login/oauth2/code/google
```

### Public prototype

```text
GET /api/v1/public/tracks
GET /api/v1/preview/tracks/{trackKey}/topics/{topicKey}
```

These legacy prototype routes describe checked-in resource bundles, not the complete learner
roadmap. The frontend no longer uses the public track route. The preview topic route exists only in
the local profile; learner navigation uses the protected routes below.

### Learner

```text
GET /api/v1/learn/tracks
GET /api/v1/learn/progress
GET /api/v1/learn/roadmap
GET /api/v1/learn/tracks/{trackKey}/topics/{topicKey}
GET /api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress
PUT /api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/completion
DELETE /api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/completion
PUT /api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/checkpoints/{checkpointKey}
DELETE /api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/checkpoints/{checkpointKey}
```

`GET /api/v1/learn/tracks` returns active granted tracks. For an administrator it returns every
active track except tracks explicitly removed from that administrator's personal roadmap. A
response contains active topics and disabled `COMING_SOON` topic metadata in sibling `position`
order; archived topics remain hidden.

`GET /api/v1/learn/progress` returns completed and total published-material counts overall and per
accessible track, plus each published topic's `NOT_STARTED`, `IN_PROGRESS`, or `COMPLETED` state.
Each published material topic has equal weight. Sections, coming-soon and archived topics, and
ungranted tracks are excluded. Percentages and aggregate states are not persisted.

### Administrator

```text
GET  /api/v1/admin/users

GET    /api/v1/admin/users/{userId}/track-grants
POST   /api/v1/admin/users/{userId}/track-grants
DELETE /api/v1/admin/users/{userId}/track-grants/{trackKey}
GET    /api/v1/admin/users/{userId}/roadmap
PUT    /api/v1/admin/users/{userId}/roadmap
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
    User->>Web: Continue with Google (optionally remember for 30 days)
    Web->>API: Open /oauth2/authorization/google
    API->>Google: OIDC authorization request
    Google-->>API: Verified callback
    API->>DB: Create ACTIVE user, identity, and USER role
    API-->>Web: Redirect to public landing and set opaque session cookie
```

The login page can request a persistent server-side session with a rolling 30-day inactivity
timeout. Without that explicit choice, the cookie remains browser-scoped and the session uses the
default 30-minute idle timeout. The choice is carried through the OAuth redirect without exposing
authentication data to frontend storage. The callback validates the provider response and requires
a verified email. Repeated login reuses the same external identity.

## Local credential signup

```mermaid
sequenceDiagram
    actor User
    participant Web as React
    participant API as Spring Boot
    participant DB as PostgreSQL
    User->>Web: Enter username, email, password, and confirmation
    Web->>Web: Show match or mismatch feedback
    Web->>API: GET /auth/csrf
    Web->>API: POST /auth/registrations with both password fields + CSRF
    API->>API: Reject mismatched password fields
    API->>DB: Create ACTIVE user, salted PBKDF2 credential, and USER role
    Web->>API: POST /auth/login + CSRF
    API-->>Web: Set opaque server-side session cookie
```

Usernames and emails are normalized for lookup. Login accepts either value and returns one generic
`401` for an unknown account or incorrect password. A local email is not ownership-verified and
cannot bootstrap an administrator, reserve a verified Google email, or attach itself to an existing
Google account. Pre-authentication CSRF uses a same-origin cookie rather than a server-side session.
Small-instance global and per-client limits protect CSRF bootstrap, login, and registration;
password reset, provider linking, CAPTCHA, and email verification are separate future flows.
The frontend provides immediate confirmation feedback, while the backend independently requires
the password and confirmation to match. Only the password hash is persisted; the confirmation is
discarded after validation.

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
already-active grant is safe. The user list includes learners and administrators in separate
frontend tabs. For learners, these operations grant or revoke curriculum access. Administrators
retain system-wide content access, so the same controls include or remove tracks only from that
administrator's personal roadmap.
An administrator can configure only their own administrator account; another administrator's
personal track selection and graph return `403`.

`GET /api/v1/admin/users/{userId}/roadmap` returns its directed track edges, terminal connections,
canvas node positions, and current version. `PUT /api/v1/admin/users/{userId}/roadmap` atomically
replaces those relationships between accessible tracks and must include that observed version.
Self edges, duplicates, inaccessible tracks, cycles, or a graph in which a track is not reachable
from Start or cannot reach End return `400`; any stale replacement returns `409` and can be retried
after GET. Omitting `nodes` preserves current positions, while omitting terminal arrays infers
source and sink tracks for older API clients. Learners receive only graph data for tracks they can
access. Start and End are service nodes rather than curriculum tracks. Start may fan out to multiple
root tracks and multiple leaf tracks may converge into End, while a connection from track A to
track B means B follows A.

`GET /api/v1/admin/roadmap-templates` lists administrator-visible templates; `GET
/api/v1/admin/roadmap-templates/{templateId}` returns its graph. `POST` creates one, `PUT
/api/v1/admin/roadmap-templates/{templateId}` replaces it using its observed version, and
`DELETE` removes it using `expectedVersion`. All mutations require CSRF. `POST
/api/v1/admin/users/{userId}/roadmap-template` applies the selected template version together with
the user's observed roadmap version. The backend locks that template revision while loading its
graph and atomically reconciles the user's personal track selection and graph; a stale template or
roadmap returns `409` without changing either.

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

PostgreSQL stores completion facts under ADR 0009. The authenticated progress endpoints derive the
learner from the session, hide inaccessible topics and unknown checkpoints with `404`, and require
CSRF for `PUT` and `DELETE`. The response contains sorted completed checkpoint keys; aggregate
progress remains derived from the response's required checkpoint keys. The topic-completion
endpoint marks or clears every required authored checkpoint in one transaction, so the roadmap
checkbox and the detailed reader cannot disagree. Whole-topic mutations use PostgreSQL
`SERIALIZABLE`; a rare concurrent opposite update returns `409` for the client to reload and retry.

The database primary key rejects simultaneous duplicate completion writes. The API reports that
rare race as `409`, allowing the client to reload the already-completed state without application
locks or a database upsert.

Authenticated roadmap and reader checkboxes synchronize through these endpoints. Public preview
routes remain intentionally device-local because they have no learner identity.
