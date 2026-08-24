create table learning_track (
  id uuid primary key default gen_random_uuid(),
  slug varchar(100) not null unique,
  title varchar(200) not null,
  kind varchar(20) not null,
  availability varchar(20) not null,
  position integer not null,
  visible_in_selector boolean not null default true,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint learning_track_kind_check check (kind in ('SHARED', 'CURRICULUM')),
  constraint learning_track_availability_check check (availability in ('ACTIVE', 'COMING_SOON', 'ARCHIVED')),
  constraint learning_track_position_check check (position > 0)
);

create table learning_module (
  id uuid primary key default gen_random_uuid(),
  track_id uuid not null references learning_track (id),
  slug varchar(100) not null,
  title varchar(200) not null,
  description text not null,
  position integer not null,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint learning_module_position_check check (position > 0),
  constraint learning_module_track_slug_unique unique (track_id, slug),
  constraint learning_module_track_position_unique unique (track_id, position)
);

create table learning_module_revision (
  id uuid primary key default gen_random_uuid(),
  module_id uuid not null references learning_module (id),
  revision_number integer not null,
  status varchar(20) not null,
  resource_path varchar(500) not null,
  resource_sha256 char(64) not null,
  created_at timestamptz not null default current_timestamp,
  published_at timestamptz,
  constraint learning_module_revision_number_check check (revision_number > 0),
  constraint learning_module_revision_status_check check (status in ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
  constraint learning_module_revision_resource_path_check check (
    resource_path ~ '^curriculum(/[a-z0-9][a-z0-9-]*)+/[a-zA-Z0-9._-]+[.]yaml$'
  ),
  constraint learning_module_revision_resource_sha256_check check (
    resource_sha256 ~ '^[0-9a-f]{64}$'
  ),
  constraint learning_module_revision_unique unique (module_id, revision_number)
);
