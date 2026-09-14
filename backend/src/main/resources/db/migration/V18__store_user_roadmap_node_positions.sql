create table user_roadmap_node_position (
  user_id uuid not null references user_roadmap (user_id) on delete cascade,
  track_id uuid not null references track (id),
  x integer not null,
  y integer not null,
  primary key (user_id, track_id),
  constraint user_roadmap_node_position_x_check check (x between 0 and 5000),
  constraint user_roadmap_node_position_y_check check (y between 0 and 5000)
);

insert into user_roadmap_node_position (user_id, track_id, x, y)
select
  roadmap.user_id,
  track.id,
  case track.key
    when 'algorithms' then 40
    when 'system-design' then 320
    when 'behavioral' then 600
    when 'cv' then 600
    when 'job-search' then 850
    else 40 + track.position * 220
  end,
  case track.key
    when 'algorithms' then 300
    when 'system-design' then 300
    when 'behavioral' then 100
    when 'cv' then 500
    when 'job-search' then 300
    else 300
  end
from user_roadmap roadmap
cross join track;
