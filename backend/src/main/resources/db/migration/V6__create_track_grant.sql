create table track_grant (
  user_id uuid not null references app_user (id),
  track_id uuid not null references learning_track (id),
  status varchar(20) not null,
  source varchar(20) not null,
  granted_by uuid not null references app_user (id),
  granted_at timestamptz not null,
  revoked_at timestamptz,
  expires_at timestamptz,
  primary key (user_id, track_id),
  constraint track_grant_status_check check (status in ('ACTIVE', 'REVOKED')),
  constraint track_grant_source_check check (source in ('MANUAL', 'SUBSCRIPTION')),
  constraint track_grant_revocation_check check (
    (status = 'ACTIVE' and revoked_at is null)
    or (status = 'REVOKED' and revoked_at is not null)
  ),
  constraint track_grant_expiry_check check (expires_at is null or expires_at > granted_at)
);

create index track_grant_track_status_index on track_grant (track_id, status);

alter table admin_audit_log
add column track_id uuid references learning_track (id);
