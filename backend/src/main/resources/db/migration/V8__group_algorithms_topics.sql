insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  'data-structures-and-algorithms',
  'Data Structures and Algorithms',
  'Study core data structures, algorithmic techniques, and coding interview practice.',
  'ACTIVE',
  100,
  'SECTION',
  null,
  null
from track
where track.key = 'algorithms';

update topic child
set
  parent_topic_id = parent.id,
  position = case child.key
    when 'coding-mocks' then 1
    when 'arrays-and-lists' then 2
    when 'map' then 3
    when 'stack-and-queue' then 4
    when 'heap-priority-queue' then 5
    when 'trees' then 6
    when 'graphs' then 7
    when 'tries' then 8
    when 'strings' then 9
    when 'backtracking' then 10
    when 'greedy' then 11
    when 'dynamic-programming' then 12
  end,
  updated_at = current_timestamp
from topic parent
join track on track.id = parent.track_id
where track.key = 'algorithms'
  and parent.key = 'data-structures-and-algorithms'
  and child.track_id = track.id
  and child.key in (
    'coding-mocks',
    'arrays-and-lists',
    'map',
    'stack-and-queue',
    'heap-priority-queue',
    'trees',
    'graphs',
    'tries',
    'strings',
    'backtracking',
    'greedy',
    'dynamic-programming'
  );

update topic section
set position = 2, updated_at = current_timestamp
from track
where track.id = section.track_id
  and track.key = 'algorithms'
  and section.key = 'data-structures-and-algorithms';
