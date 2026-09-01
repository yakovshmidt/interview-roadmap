create table app_user (
  id uuid primary key default gen_random_uuid(),
  email varchar(320) not null unique,
  display_name varchar(200) not null,
  avatar_url varchar(2048),
  status varchar(20) not null,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  last_login_at timestamptz,
  constraint app_user_email_normalized_check check (email = lower(email)),
  constraint app_user_status_check check (status in ('PENDING', 'ACTIVE', 'REJECTED', 'SUSPENDED'))
);

create table external_identity (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references app_user (id),
  provider varchar(20) not null,
  issuer varchar(500) not null,
  subject varchar(500) not null,
  email_at_login varchar(320) not null,
  created_at timestamptz not null default current_timestamp,
  constraint external_identity_provider_check check (provider in ('GOOGLE')),
  constraint external_identity_email_at_login_normalized_check check (
    email_at_login = lower(email_at_login)
  ),
  constraint external_identity_provider_issuer_subject_unique unique (provider, issuer, subject),
  constraint external_identity_user_provider_issuer_unique unique (user_id, provider, issuer)
);

create table user_role (
  user_id uuid not null references app_user (id),
  role varchar(20) not null,
  primary key (user_id, role),
  constraint user_role_role_check check (role in ('USER', 'ADMIN'))
);

create table access_request (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references app_user (id),
  status varchar(20) not null,
  requested_at timestamptz not null default current_timestamp,
  resolved_at timestamptz,
  resolved_by uuid references app_user (id),
  decision_note text,
  constraint access_request_status_check check (status in ('PENDING', 'APPROVED', 'REJECTED')),
  constraint access_request_resolution_check check (
    (status = 'PENDING' and resolved_at is null and resolved_by is null)
    or (status in ('APPROVED', 'REJECTED') and resolved_at is not null and resolved_by is not null)
  )
);

create unique index access_request_one_pending_per_user on access_request (user_id)
where status = 'PENDING';

create index access_request_pending_requested_at_index on access_request (requested_at)
where status = 'PENDING';

create index external_identity_user_id_index on external_identity (user_id);

create function access_request_resolver_must_be_admin()
returns trigger
language plpgsql
as $$
begin
  if new.status in ('APPROVED', 'REJECTED') then
    if new.resolved_by = new.user_id then
      raise exception 'an access request cannot be resolved by its requester';
    end if;

    if not exists (
      select 1
      from user_role
      where user_id = new.resolved_by
        and role = 'ADMIN'
    ) then
      raise exception 'an access request must be resolved by an administrator';
    end if;
  end if;

  return new;
end;
$$;

create trigger access_request_resolver_role_check
before insert or update of status, resolved_by, user_id on access_request
for each row
execute function access_request_resolver_must_be_admin();
