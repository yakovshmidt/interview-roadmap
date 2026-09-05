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
  parent_topic_id uuid,
  key varchar(100) not null,
  title varchar(200) not null,
  description text not null,
  availability varchar(20) not null,
  position integer not null,
  kind varchar(20) not null,
  resource_path varchar(500),
  resource_sha256 varchar(64),
  created_at timestamptz not null default current_timestamp,
  updated_at timestamptz not null default current_timestamp,
  constraint topic_availability_check check (availability in ('ACTIVE', 'COMING_SOON', 'ARCHIVED')),
  constraint topic_kind_check check (kind in ('SECTION', 'MATERIAL')),
  constraint topic_position_check check (position > 0),
  constraint topic_resource_path_check check (
    resource_path is null
    or resource_path ~ '^curriculum(/[a-z0-9][a-z0-9-]*)+/[a-zA-Z0-9._-]+[.]yaml$'
  ),
  constraint topic_resource_sha256_check check (
    resource_sha256 is null or resource_sha256 ~ '^[0-9a-f]{64}$'
  ),
  constraint topic_content_kind_check check (
    (kind = 'SECTION' and resource_path is null and resource_sha256 is null)
    or (kind = 'MATERIAL' and resource_path is not null and resource_sha256 is not null)
  ),
  constraint topic_not_own_parent_check check (parent_topic_id is null or parent_topic_id <> id),
  constraint topic_id_track_unique unique (id, track_id),
  constraint topic_track_key_unique unique (track_id, key),
  constraint topic_parent_track_foreign_key foreign key (parent_topic_id, track_id)
    references topic (id, track_id),
  constraint topic_sibling_position_unique unique nulls not distinct (
    track_id, parent_topic_id, position
  )
);
