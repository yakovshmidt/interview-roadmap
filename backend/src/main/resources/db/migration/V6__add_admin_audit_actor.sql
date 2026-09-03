alter table admin_audit_log rename column user_id to target_user_id;

alter index admin_audit_log_user_created_at_index
rename to admin_audit_log_target_user_created_at_index;

alter table admin_audit_log
add column actor_user_id uuid references app_user (id);

create index admin_audit_log_actor_user_created_at_index
on admin_audit_log (actor_user_id, created_at desc);
