create table user_roadmap_terminal_edge (
  user_id uuid not null references user_roadmap (user_id) on delete cascade,
  terminal varchar(10) not null,
  track_id uuid not null references track (id),
  primary key (user_id, terminal, track_id),
  constraint user_roadmap_terminal_edge_kind_check check (terminal in ('START', 'END'))
);

with accessible_track as (
  select roadmap.user_id, track.id as track_id
  from user_roadmap roadmap
  cross join track
  where track.availability = 'ACTIVE'
    and (
      (
        exists (
          select 1 from user_role
          where user_role.user_id = roadmap.user_id and user_role.role = 'ADMIN'
        )
        and not exists (
          select 1 from track_grant
          where track_grant.user_id = roadmap.user_id
            and track_grant.track_id = track.id
            and track_grant.status = 'REVOKED'
        )
      )
      or exists (
        select 1 from track_grant
        where track_grant.user_id = roadmap.user_id
          and track_grant.track_id = track.id
          and track_grant.status = 'ACTIVE'
      )
    )
), accessible_edge as (
  select edge.user_id, edge.predecessor_track_id, edge.successor_track_id
  from user_roadmap_edge edge
  join accessible_track predecessor
    on predecessor.user_id = edge.user_id and predecessor.track_id = edge.predecessor_track_id
  join accessible_track successor
    on successor.user_id = edge.user_id and successor.track_id = edge.successor_track_id
)
insert into user_roadmap_terminal_edge (user_id, terminal, track_id)
select accessible.user_id, 'START', accessible.track_id
from accessible_track accessible
where not exists (
  select 1 from accessible_edge edge
  where edge.user_id = accessible.user_id and edge.successor_track_id = accessible.track_id
)
union all
select accessible.user_id, 'END', accessible.track_id
from accessible_track accessible
where not exists (
  select 1 from accessible_edge edge
  where edge.user_id = accessible.user_id and edge.predecessor_track_id = accessible.track_id
);

create index user_roadmap_terminal_edge_track_index
on user_roadmap_terminal_edge (user_id, track_id);
