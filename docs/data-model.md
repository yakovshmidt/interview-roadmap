# Data Model

All primary identifiers are UUIDs. All timestamps use PostgreSQL `timestamptz`. State values use
`varchar` columns with database check constraints instead of PostgreSQL enum types.

## Identity and access

```text
app_user
  id
  version                     optimistic-lock version
  email                       normalized; unique within its verification class
  email_verified              provider-verified identity or unverified local contact address
  display_name
  avatar_url
  status                      ACTIVE | SUSPENDED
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

local_credential
  user_id                     → app_user, primary key
  username                    unique and normalized
  password_hash               salted PBKDF2 only; never returned or logged
  created_at
  updated_at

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
  roadmap_template_id         → roadmap_template identifier, optional action context
  roadmap_template_version    template revision used by the action, optional
  created_at
```

Template creation, update, deletion, and application are attributed with
`ROADMAP_TEMPLATE_CREATED`, `ROADMAP_TEMPLATE_UPDATED`, `ROADMAP_TEMPLATE_DELETED`, and
`ROADMAP_TEMPLATE_APPLIED`. Application targets the learner; template administration targets the
administrator who performed it.

New Google and local accounts are immediately `ACTIVE`. `SUSPENDED` is reserved for an explicit
future account-blocking action. Curriculum access is represented only by track grants. Local
registration does not verify email ownership and therefore never bootstraps an administrator.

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
  parent_topic_id             → topic, nullable for a root topic
  kind                        SECTION | MATERIAL
  key
  title
  description
  availability                ACTIVE | COMING_SOON | ARCHIVED
  position
  resource_path               → current classpath material manifest, ACTIVE MATERIAL only
  resource_sha256             ACTIVE MATERIAL only
  created_at
  updated_at
  unique(track_id, key)
  unique(id, track_id)
  foreign key(parent_topic_id, track_id) → topic(id, track_id)
  unique nulls not distinct(track_id, parent_topic_id, position)

track_grant
  user_id                     → app_user
  track_id                    → track
  status                      ACTIVE | REVOKED
  granted_by                  → app_user
  granted_at
  revoked_at
  primary key(user_id, track_id)

user_roadmap
  user_id                     → app_user
  version                     compare-and-swap version for atomic graph replacement

user_roadmap_edge
  user_id                     → user_roadmap
  predecessor_track_id        → track
  successor_track_id          → track
  primary key(user_id, predecessor_track_id, successor_track_id)

user_roadmap_node_position
  user_id                     → user_roadmap
  track_id                    → track
  x, y                        administrator canvas coordinates
  primary key(user_id, track_id)

topic_checkpoint_completion
  user_id                     → app_user
  topic_id                    → topic
  checkpoint_key              stable key from the topic resource bundle
  completed_at
  primary key(user_id, topic_id, checkpoint_key)
```

An `ACTIVE` material must reference a reviewed resource bundle. A `COMING_SOON` material may omit
both resource fields and is exposed only as disabled roadmap metadata. `ARCHIVED` topics are not
returned to learners.

A grant exposes every active topic plus disabled coming-soon metadata in the track. For a learner,
`ACTIVE` and `REVOKED` directly represent curriculum access. An administrator has system-wide
content access independently: a missing or `ACTIVE` grant includes a track in their personal
roadmap, while an explicit `REVOKED` row removes only that personal-roadmap node. Topics form an
adjacency-list tree and siblings are ordered by `position`. There are no release,
assignment, topic-grant, or content-version tables in the current model.

Each user's roadmap is a directed acyclic graph over complete tracks. Exact directed edges support
sequential work, parallel branches, and convergence. `Start` and `End` are terminal graph concepts,
not track rows: Start may lead to several root tracks and several leaf tracks may converge into End. Every
accessible track must be reachable from Start and must be able to reach End, so the whole roadmap
stays inside one preparation flow. `user_roadmap_terminal_edge` persists those terminal-to-track
relationships separately from track-to-track edges. Canvas coordinates are persisted only for
track nodes; the UI positions terminals. A full replacement includes the version observed by its
editor and claims `user_roadmap.version`, so concurrent or later stale replacements conflict
instead of silently overwriting newer work.

Reusable administrator-managed roadmaps use `roadmap_template` plus normalized track, edge, and
terminal-edge child tables. A template stores the complete set of included tracks, canvas
positions, directed edges, and Start/End connections. Its own version protects template updates.
Applying a template runs in one transaction: personal track selection is reconciled first, then
the user's versioned graph is replaced. A stale user-roadmap version rolls back both changes.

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

## Learner progress

Each row in `topic_checkpoint_completion` represents one completed material, problem, resource,
quiz item, or other authored checkpoint. Absence of the row means incomplete. Topic and track
percentages are derived from these rows and the current resource bundle rather than stored.

The service layer accepts only normalized checkpoint keys. The future progress API must also check
topic access and confirm that the key exists in the current resource bundle before persisting it.

## Current access rule

The backend returns a topic only when all conditions hold:

```text
authenticated session
AND app_user.status = ACTIVE
AND (user has ADMIN role OR owns an ACTIVE grant for the requested track)
AND topic.track_id = requested track.id
AND track.availability = ACTIVE
AND topic.availability = ACTIVE
```

Frontend route guards are never the authorization source of truth.

Local registration sends password confirmation for validation but never stores it. The database
contains only the salted password hash in `local_credential`.

## Deferred data

Quiz attempt history, stored scores, per-topic grants, schedules, payments, and subscriptions
require separate product decisions before tables are added.
