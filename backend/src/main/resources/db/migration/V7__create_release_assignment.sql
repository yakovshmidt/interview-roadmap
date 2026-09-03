create table content_release (
  id uuid primary key default gen_random_uuid(),
  track_id uuid not null references learning_track (id),
  key varchar(100) not null,
  version_number integer not null,
  title varchar(200) not null,
  description text not null,
  status varchar(20) not null,
  assignment_policy varchar(20) not null,
  supersedes_release_id uuid references content_release (id),
  created_by uuid not null references app_user (id),
  created_at timestamptz not null default current_timestamp,
  published_at timestamptz,
  constraint content_release_version_number_check check (version_number > 0),
  constraint content_release_status_check check (status in ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
  constraint content_release_assignment_policy_check check (
    assignment_policy in ('ON_APPROVAL', 'ON_TRACK_GRANT', 'MANUAL')
  ),
  constraint content_release_publication_check check (
    (status = 'DRAFT' and published_at is null)
    or (status in ('PUBLISHED', 'ARCHIVED') and published_at is not null)
  ),
  constraint content_release_track_key_version_unique unique (track_id, key, version_number)
);

create table release_assignment (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references app_user (id),
  release_id uuid not null references content_release (id),
  available_from timestamptz not null,
  status varchar(20) not null,
  assigned_by uuid not null references app_user (id),
  assigned_at timestamptz not null,
  revoked_at timestamptz,
  constraint release_assignment_status_check check (status in ('ACTIVE', 'REVOKED')),
  constraint release_assignment_revocation_check check (
    (status = 'ACTIVE' and revoked_at is null)
    or (status = 'REVOKED' and revoked_at is not null)
  ),
  constraint release_assignment_user_release_unique unique (user_id, release_id)
);

create index release_assignment_user_status_availability_index
on release_assignment (user_id, status, available_from);
