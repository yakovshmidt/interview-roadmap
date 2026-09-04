# Data Model

All primary identifiers are UUIDs. All timestamps use PostgreSQL `timestamptz`. State values use
`varchar` columns with database check constraints instead of PostgreSQL enum types.

## Identity and access

```text
app_user
  id
  version                     optimistic-lock version
  email                       unique and normalized
  display_name
  avatar_url
  status                      PENDING | ACTIVE | REJECTED | SUSPENDED
  created_at
  updated_at
  last_login_at

external_identity
  user_id                     → app_user
  provider                    GOOGLE
  issuer
  subject
  email_at_login
  unique(provider, issuer, subject)

user_role
  user_id                     → app_user
  role                        USER | ADMIN
  primary key(user_id, role)

admin_audit_log
  id
  actor_user_id               → app_user, null for system bootstrap
  target_user_id              → app_user
  action
  track_id                    → track, optional action context
  created_at
```

`app_user.status` is the source of truth for account approval. Administrator decisions remain in
the append-only audit log; a separate registration-request table is intentionally absent.

## Tracks and topics

```text
track
  id
  key                         unique
  title
  availability                ACTIVE | COMING_SOON | ARCHIVED
  position                    unique
  created_at
  updated_at

topic
  id
  track_id                    → track
  key
  title
  description
  availability                ACTIVE | COMING_SOON | ARCHIVED
  position
  resource_path               → current classpath material manifest
  resource_sha256
  created_at
  updated_at
  unique(track_id, key)
  unique(track_id, position)

track_grant
  user_id                     → app_user
  track_id                    → track
  status                      ACTIVE | REVOKED
  granted_by                  → app_user
  granted_at
  revoked_at
  primary key(user_id, track_id)
```

A grant exposes every active topic in the track. Topic order is global. There are no release,
assignment, topic-grant, or content-version tables in the current model.

## Topic resource bundle

The database stores searchable metadata, ordering, access relationships, the classpath resource
path, and a checksum. The authored text remains in the repository:

```text
curriculum/<track-key>/<topic-key>/
  material.yaml
  article.md
  quiz.yaml                    optional
```

`material.yaml` contains the ordered article, problems, resources, and optional quiz for one topic.
Changing the current bundle changes it for every learner who has that track. Git history provides
content review and rollback; runtime content history is intentionally absent.

## Current access rule

The backend returns a topic only when all conditions hold:

```text
authenticated session
AND app_user.status = ACTIVE
AND track_grant.user_id = authenticated app_user.id
AND track_grant.track_id = requested track.id
AND track_grant.status = ACTIVE
AND topic.track_id = requested track.id
AND track.availability = ACTIVE
AND topic.availability = ACTIVE
```

Learner endpoints apply this rule to administrators too; the role does not bypass a missing grant.
Any future administrator preview uses a separate, explicitly authorized and audited endpoint.
Frontend route guards are never the authorization source of truth.

## Deferred data

Completion remains local to the prototype browser under ADR 0001. Server-side progress, quiz
attempt history, per-topic grants, schedules, payments, and subscriptions require separate product
decisions before tables are added.
