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

create function validate_topic_tree() returns trigger
language plpgsql
as $$
declare
  parent_kind varchar(20);
begin
  if new.kind <> 'SECTION' and exists (
    select 1 from topic child where child.parent_topic_id = new.id
  ) then
    raise exception 'Only SECTION topics can have children' using errcode = '23514';
  end if;

  if new.parent_topic_id is null then
    return new;
  end if;

  select parent.kind
  into parent_kind
  from topic parent
  where parent.id = new.parent_topic_id
    and parent.track_id = new.track_id;

  if parent_kind is distinct from 'SECTION' then
    raise exception 'Topic parent must be a SECTION in the same track' using errcode = '23514';
  end if;

  if exists (
    with recursive ancestors (id, parent_topic_id) as (
      select parent.id, parent.parent_topic_id
      from topic parent
      where parent.id = new.parent_topic_id
      union all
      select parent.id, parent.parent_topic_id
      from topic parent
      join ancestors child on parent.id = child.parent_topic_id
    )
    select 1 from ancestors where id = new.id
  ) then
    raise exception 'Topic hierarchy cannot contain a cycle' using errcode = '23514';
  end if;

  return new;
end;
$$;

create trigger topic_tree_validation
before insert or update of parent_topic_id, track_id, kind on topic
for each row execute function validate_topic_tree();
