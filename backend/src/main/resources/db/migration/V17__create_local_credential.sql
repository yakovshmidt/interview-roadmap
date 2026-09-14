alter table app_user add column email_verified boolean not null default true;
alter table app_user drop constraint app_user_email_key;

create unique index app_user_verified_email_unique
  on app_user (email)
  where email_verified;

create unique index app_user_unverified_email_unique
  on app_user (email)
  where not email_verified;

create table local_credential (
  user_id uuid primary key references app_user (id) on delete cascade,
  username varchar(40) not null unique,
  password_hash varchar(255) not null,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint local_credential_username_normalized_check check (username = lower(username)),
  constraint local_credential_username_format_check check (
    username ~ '^[a-z0-9][a-z0-9._-]{2,39}$'
  )
);
