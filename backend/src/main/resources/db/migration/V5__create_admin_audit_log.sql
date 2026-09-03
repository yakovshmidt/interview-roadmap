create table admin_audit_log (
  id uuid primary key default gen_random_uuid(),
  actor_user_id uuid references app_user (id),
  target_user_id uuid not null references app_user (id),
  action varchar(100) not null,
  created_at timestamptz not null default current_timestamp
);

create index admin_audit_log_target_user_created_at_index
on admin_audit_log (target_user_id, created_at desc);

create index admin_audit_log_actor_user_created_at_index
on admin_audit_log (actor_user_id, created_at desc);
