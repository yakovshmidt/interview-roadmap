create table track (
  id uuid primary key default gen_random_uuid(),
  key varchar(100) not null unique,
  title varchar(200) not null,
  availability varchar(20) not null,
  position integer not null unique,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint track_availability_check check (availability in ('ACTIVE', 'COMING_SOON', 'ARCHIVED')),
  constraint track_position_check check (position > 0)
);

create table topic (
  id uuid primary key default gen_random_uuid(),
  track_id uuid not null references track (id),
  key varchar(100) not null,
  title varchar(200) not null,
  description text not null,
  availability varchar(20) not null,
  position integer not null,
  resource_path varchar(500) not null,
  resource_sha256 varchar(64) not null,
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint topic_availability_check check (availability in ('ACTIVE', 'COMING_SOON', 'ARCHIVED')),
  constraint topic_position_check check (position > 0),
  constraint topic_resource_path_check check (
    resource_path ~ '^curriculum(/[a-z0-9][a-z0-9-]*)+/[a-zA-Z0-9._-]+[.]yaml$'
  ),
  constraint topic_resource_sha256_check check (resource_sha256 ~ '^[0-9a-f]{64}$'),
  constraint topic_track_key_unique unique (track_id, key),
  constraint topic_track_position_unique unique (track_id, position)
);
