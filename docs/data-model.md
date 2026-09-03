# Data Model

All primary identifiers are UUIDs. All timestamps use PostgreSQL `timestamptz`.
State values use `varchar` columns with database check constraints rather than
PostgreSQL enum types, which keeps future migrations simpler.

## Identity and access

```text
app_user
  id
  version                     optimistic-lock version
  email                       unique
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
  track_id                     → learning_track, optional action context
  created_at
```

For the first release, `app_user.status` is the source of truth for pending,
approved, rejected, and suspended access. Administrator decisions are retained
as append-only audit entries; a separate request workflow is intentionally absent.

## Tracks and content

```text
learning_track
  id
  key                        unique
  title
  kind                        SHARED | CURRICULUM
  availability                ACTIVE | COMING_SOON | ARCHIVED
  position
  visible_in_selector

track_grant
  user_id                     → app_user
  track_id                    → learning_track
  status                      ACTIVE | REVOKED
  granted_by                  → app_user
  granted_at
  revoked_at
  expires_at
  unique(user_id, track_id)

learning_module
  id
  track_id                    → learning_track
  key
  title
  description
  position

learning_module_version
  id
  module_id                   → learning_module
  version_number
  status                      DRAFT | PUBLISHED | ARCHIVED
  resource_path               → immutable versioned curriculum manifest
  resource_sha256
  created_at
  published_at
  unique(module_id, version_number)

content_item
  id
  module_id                   → learning_module
  type                        ARTICLE | PROBLEM | QUIZ | EXTERNAL_ACTIVITY
  stable_key
  archived_at

content_revision
  id
  content_item_id             → content_item
  revision_number
  status                      DRAFT | PUBLISHED | ARCHIVED
  title
  summary
  module_version_id           → learning_module_version
  resource_entry_id           → entry within the immutable resource bundle
  estimated_minutes
  created_by                  → app_user
  created_at
  published_at
  unique(content_item_id, revision_number)
```

Type-specific tables use the same revision identifier:

```text
problem_revision
  content_revision_id         → content_revision
  provider
  external_url
  difficulty                  EASY | MEDIUM | HARD
  problem_reference

quiz_revision
  content_revision_id         → content_revision
  passing_percent
  completion_rule             SUBMITTED | PASSED

quiz_question
  id
  quiz_revision_id            → quiz_revision
  position
  type                        SINGLE_CHOICE | TRUE_FALSE
  prompt_markdown

quiz_option
  id
  question_id                 → quiz_question
  position
  text_markdown
  is_correct
  explanation_markdown
```

## Releases and assignments

```text
content_release
  id
  track_id                    → learning_track
  key
  version_number
  title
  description
  status                      DRAFT | PUBLISHED | ARCHIVED
  assignment_policy           ON_APPROVAL | ON_TRACK_GRANT | MANUAL
  supersedes_release_id       → content_release
  created_by                  → app_user
  published_at
  unique(track_id, key, version_number)

release_item
  id
  release_id                  → content_release
  content_revision_id         → content_revision
  position
  requirement                 REQUIRED | RECOMMENDED | OPTIONAL
  completion_policy           MANUAL | QUIZ_SUBMITTED | QUIZ_PASSED | NONE
  unique(release_id, position)

release_assignment
  id
  user_id                     → app_user
  release_id                  → content_release
  available_from
  status                      ACTIVE | REVOKED
  assigned_by                 → app_user
  assigned_at
  revoked_at
  unique(user_id, release_id)
```

## Progress and quiz attempts

```text
item_progress
  release_assignment_id       → release_assignment
  release_item_id             → release_item
  completed
  completed_at
  updated_at
  primary key(release_assignment_id, release_item_id)

quiz_attempt
  id
  user_id                     → app_user
  release_assignment_id       → release_assignment
  release_item_id             → release_item
  attempt_number
  score
  max_score
  passed
  submitted_at
  idempotency_key
  unique(user_id, idempotency_key)

quiz_answer
  attempt_id                  → quiz_attempt
  question_id                 → quiz_question
  selected_option_id          → quiz_option
  primary key(attempt_id, question_id)
```

Progress is derived rather than stored as a percentage:

```text
denominator = available REQUIRED release items whose completion policy is not NONE
numerator   = completed progress rows for those release items
percentage  = numerator / denominator
```

Published content revisions and releases are immutable. A content item may have
one published revision and a newer draft revision at the same time. A database
constraint ensures an `item_progress` or `quiz_attempt` can only combine a
release assignment with an item from that same release. Quiz-answer constraints
likewise ensure the selected option belongs to the recorded question and quiz
revision.

Email is normalized and unique for contact and administrator allowlisting, but
the OIDC `(provider, issuer, subject)` tuple is the durable login identity. A
changed Google email therefore does not create a second account.

## Operational tables

```text
notification_outbox
  id
  type
  payload_json
  status
  attempts
  available_at
  sent_at

```

`admin_audit_log` is defined under Identity and access above.

## Deferred tables

Payments and subscriptions are intentionally deferred. A future subscription
entitlement will create or expire `track_grant` records through the same
application use cases used by the administrator. Billing rules will not be
embedded into content or progress tables.
