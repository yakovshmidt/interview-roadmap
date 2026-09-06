update topic coding_mocks
set
  parent_topic_id = foundations.id,
  position = 4,
  updated_at = current_timestamp
from topic foundations
join track on track.id = foundations.track_id
where track.key = 'algorithms'
  and foundations.key = 'foundations'
  and coding_mocks.track_id = track.id
  and coding_mocks.key = 'coding-mocks';

update topic child
set position = child.position + 100, updated_at = current_timestamp
from topic parent
join track on track.id = parent.track_id
where track.key = 'algorithms'
  and parent.key = 'data-structures-and-algorithms'
  and child.parent_topic_id = parent.id;

update topic child
set position = child.position - 101, updated_at = current_timestamp
from topic parent
join track on track.id = parent.track_id
where track.key = 'algorithms'
  and parent.key = 'data-structures-and-algorithms'
  and child.parent_topic_id = parent.id;

update topic section
set
  description = 'Study core data structures and algorithmic techniques.',
  updated_at = current_timestamp
from track
where track.id = section.track_id
  and track.key = 'algorithms'
  and section.key = 'data-structures-and-algorithms';
