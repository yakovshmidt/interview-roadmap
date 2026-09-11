create table user_roadmap (
  user_id uuid primary key references app_user (id),
  version bigint not null default 0
);

insert into user_roadmap (user_id)
select id from app_user;

create table user_roadmap_edge (
  user_id uuid not null references user_roadmap (user_id),
  predecessor_track_id uuid not null references track (id),
  successor_track_id uuid not null references track (id),
  primary key (user_id, predecessor_track_id, successor_track_id),
  constraint user_roadmap_edge_distinct_tracks_check
    check (predecessor_track_id <> successor_track_id)
);

create index user_roadmap_edge_successor_index
on user_roadmap_edge (user_id, successor_track_id);

with default_edge (predecessor_key, successor_key) as (
  values
    ('algorithms', 'system-design'),
    ('system-design', 'behavioral'),
    ('system-design', 'cv'),
    ('behavioral', 'job-search'),
    ('cv', 'job-search')
)
insert into user_roadmap_edge (user_id, predecessor_track_id, successor_track_id)
select app_user.id, predecessor.id, successor.id
from app_user
cross join default_edge
join track predecessor on predecessor.key = default_edge.predecessor_key
join track successor on successor.key = default_edge.successor_key;
