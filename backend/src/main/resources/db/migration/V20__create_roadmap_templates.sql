create table roadmap_template (
  id uuid primary key,
  name varchar(120) not null unique,
  description varchar(500) not null,
  version bigint not null default 0,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  constraint roadmap_template_name_not_blank_check check (btrim(name) <> '')
);

create table roadmap_template_track (
  template_id uuid not null references roadmap_template (id) on delete cascade,
  track_id uuid not null references track (id),
  x integer not null,
  y integer not null,
  primary key (template_id, track_id),
  constraint roadmap_template_track_x_check check (x between 0 and 5000),
  constraint roadmap_template_track_y_check check (y between 0 and 5000)
);

create table roadmap_template_edge (
  template_id uuid not null references roadmap_template (id) on delete cascade,
  predecessor_track_id uuid not null references track (id),
  successor_track_id uuid not null references track (id),
  primary key (template_id, predecessor_track_id, successor_track_id),
  constraint roadmap_template_edge_distinct_tracks_check
    check (predecessor_track_id <> successor_track_id)
);

create table roadmap_template_terminal_edge (
  template_id uuid not null references roadmap_template (id) on delete cascade,
  terminal varchar(10) not null,
  track_id uuid not null references track (id),
  primary key (template_id, terminal, track_id),
  constraint roadmap_template_terminal_kind_check check (terminal in ('START', 'END'))
);

insert into roadmap_template (id, name, description, created_at, updated_at)
values (
  '77f328cc-6f95-4e35-8827-96a156c50867',
  'FAANG preparation',
  'Algorithms and system design followed by parallel behavioral and CV preparation, then job search.',
  current_timestamp,
  current_timestamp
);

insert into roadmap_template_track (template_id, track_id, x, y)
select
  '77f328cc-6f95-4e35-8827-96a156c50867',
  track.id,
  case track.key
    when 'algorithms' then 320
    when 'system-design' then 320
    when 'behavioral' then 100
    when 'cv' then 540
    when 'job-search' then 320
  end,
  case track.key
    when 'algorithms' then 40
    when 'system-design' then 300
    when 'behavioral' then 560
    when 'cv' then 560
    when 'job-search' then 820
  end
from track
where track.key in ('algorithms', 'system-design', 'behavioral', 'cv', 'job-search');

with template_edge (predecessor_key, successor_key) as (
  values
    ('algorithms', 'system-design'),
    ('system-design', 'behavioral'),
    ('system-design', 'cv'),
    ('behavioral', 'job-search'),
    ('cv', 'job-search')
)
insert into roadmap_template_edge (template_id, predecessor_track_id, successor_track_id)
select
  '77f328cc-6f95-4e35-8827-96a156c50867',
  predecessor.id,
  successor.id
from template_edge
join track predecessor on predecessor.key = template_edge.predecessor_key
join track successor on successor.key = template_edge.successor_key;

insert into roadmap_template_terminal_edge (template_id, terminal, track_id)
select '77f328cc-6f95-4e35-8827-96a156c50867'::uuid, 'START', id
from track
where key = 'algorithms'
union all
select '77f328cc-6f95-4e35-8827-96a156c50867'::uuid, 'END', id
from track
where key = 'job-search';
