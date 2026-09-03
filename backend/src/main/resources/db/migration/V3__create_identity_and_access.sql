create table app_user (
  id uuid primary key default gen_random_uuid(),
  version bigint not null default 0,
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

create index external_identity_user_id_index on external_identity (user_id);
