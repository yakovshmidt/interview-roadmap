create table admin_audit_log (
  id uuid primary key default gen_random_uuid(),
  admin_user_id uuid not null references app_user (id),
  action varchar(100) not null,
  target_type varchar(100) not null,
  target_id uuid not null,
  details_json jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default current_timestamp
);

create index admin_audit_log_admin_created_at_index
on admin_audit_log (admin_user_id, created_at desc);

create index admin_audit_log_target_index
on admin_audit_log (target_type, target_id, created_at desc);
