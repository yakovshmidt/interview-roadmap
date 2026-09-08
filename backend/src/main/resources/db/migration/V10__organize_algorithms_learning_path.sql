update topic
set position = position + 1000, updated_at = current_timestamp
where track_id = (select id from track where key = 'algorithms')
  and parent_topic_id is null;

with section_catalog (key, title, description, position) as (
  values
    ('arrays-strings-and-hashing', 'Arrays, Strings and Hashing', 'Build fluency with sequential data and constant-time lookup before learning the patterns that depend on them.', 2),
    ('stacks-queues-and-heaps', 'Stacks, Queues and Heaps', 'Move from basic ordered processing to monotonic structures and priority-based retrieval.', 3),
    ('recursion-and-exhaustive-search', 'Recursion and Exhaustive Search', 'Use recursive state exploration as the foundation for backtracking and later traversal techniques.', 4),
    ('trees-and-tries', 'Trees and Tries', 'Apply recursive traversal to hierarchical data before moving to general graphs.', 5),
    ('graph-algorithms', 'Graphs', 'Extend traversal to networks, dependencies, connectivity, and path-finding problems.', 6),
    ('optimization-techniques', 'Optimization Techniques', 'Choose locally optimal steps or reuse overlapping work when direct enumeration is too expensive.', 7),
    ('interview-practice', 'Interview Practice', 'Combine the complete problem-solving path in realistic coding interview practice.', 8)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  section.key,
  section.title,
  section.description,
  'ACTIVE',
  section.position,
  'SECTION',
  null,
  null
from section_catalog section
join track on track.key = 'algorithms';

update topic foundations
set position = 1, updated_at = current_timestamp
from track
where foundations.track_id = track.id
  and track.key = 'algorithms'
  and foundations.key = 'foundations';

with placement (topic_key, parent_key, position) as (
  values
    ('leetcode-problem-solving', 'foundations', 1),
    ('time-complexity', 'foundations', 2),
    ('space-complexity', 'foundations', 3),
    ('arrays-and-lists', 'arrays-strings-and-hashing', 1),
    ('map', 'arrays-strings-and-hashing', 2),
    ('strings', 'arrays-strings-and-hashing', 3),
    ('stack-and-queue', 'stacks-queues-and-heaps', 1),
    ('heap-priority-queue', 'stacks-queues-and-heaps', 2),
    ('backtracking', 'recursion-and-exhaustive-search', 1),
    ('trees', 'trees-and-tries', 1),
    ('tries', 'trees-and-tries', 2),
    ('graphs', 'graph-algorithms', 1),
    ('greedy', 'optimization-techniques', 1),
    ('dynamic-programming', 'optimization-techniques', 2),
    ('coding-mocks', 'interview-practice', 1)
)
update topic material
set
  parent_topic_id = parent.id,
  position = placement.position,
  updated_at = current_timestamp
from placement
join track on track.key = 'algorithms'
join topic parent on parent.track_id = track.id and parent.key = placement.parent_key
where material.track_id = track.id
  and material.key = placement.topic_key;

delete from topic
where track_id = (select id from track where key = 'algorithms')
  and key = 'data-structures-and-algorithms';
