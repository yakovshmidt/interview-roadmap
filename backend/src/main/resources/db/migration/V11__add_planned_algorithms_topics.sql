alter table topic drop constraint topic_content_kind_check;

alter table topic add constraint topic_content_kind_check check (
  (kind = 'SECTION' and resource_path is null and resource_sha256 is null)
  or (
    kind = 'MATERIAL'
    and (
      (resource_path is null and resource_sha256 is null)
      or (resource_path is not null and resource_sha256 is not null)
    )
    and (
      availability = 'COMING_SOON'
      or (resource_path is not null and resource_sha256 is not null)
    )
  )
);

update topic
set position = position + 100, updated_at = current_timestamp
where track_id = (select id from track where key = 'algorithms')
  and parent_topic_id is null
  and position >= 5;

insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  'sorting-and-ordering',
  'Sorting and Ordering',
  'Turn ordering into a tool for comparison, selection, interval processing, and faster search.',
  'ACTIVE',
  5,
  'SECTION',
  null,
  null
from track
where track.key = 'algorithms';

update topic
set position = position - 99, updated_at = current_timestamp
where track_id = (select id from track where key = 'algorithms')
  and parent_topic_id is null
  and position >= 100;

update topic child
set position = child.position + 100, updated_at = current_timestamp
from topic parent, track
where child.parent_topic_id = parent.id
  and parent.track_id = track.id
  and track.key = 'algorithms'
  and parent.key in (
    'arrays-strings-and-hashing',
    'stacks-queues-and-heaps',
    'recursion-and-exhaustive-search',
    'trees-and-tries',
    'graph-algorithms',
    'optimization-techniques'
  );

with placement (topic_key, parent_key, position) as (
  values
    ('arrays-and-lists', 'arrays-strings-and-hashing', 1),
    ('map', 'arrays-strings-and-hashing', 2),
    ('strings', 'arrays-strings-and-hashing', 3),
    ('stack-and-queue', 'stacks-queues-and-heaps', 1),
    ('heap-priority-queue', 'stacks-queues-and-heaps', 4),
    ('backtracking', 'recursion-and-exhaustive-search', 3),
    ('trees', 'trees-and-tries', 1),
    ('tries', 'trees-and-tries', 5),
    ('graphs', 'graph-algorithms', 1),
    ('greedy', 'optimization-techniques', 1),
    ('dynamic-programming', 'optimization-techniques', 2)
)
update topic material
set position = placement.position, updated_at = current_timestamp
from placement, track, topic parent
where track.key = 'algorithms'
  and parent.track_id = track.id
  and parent.key = placement.parent_key
  and material.track_id = track.id
  and material.parent_topic_id = parent.id
  and material.key = placement.topic_key;

with planned_topic (parent_key, key, title, description, position) as (
  values
    ('arrays-strings-and-hashing', 'two-pointers', 'Two Pointers', 'Coordinate two positions to scan arrays and strings without repeated work.', 4),
    ('arrays-strings-and-hashing', 'sliding-window', 'Sliding Window', 'Reuse a moving range to solve contiguous sequence problems efficiently.', 5),
    ('arrays-strings-and-hashing', 'prefix-sums', 'Prefix Sums', 'Precompute cumulative values for fast range and balance queries.', 6),
    ('arrays-strings-and-hashing', 'binary-search', 'Binary Search', 'Exploit ordered search spaces and monotonic conditions to discard half the candidates.', 7),
    ('stacks-queues-and-heaps', 'monotonic-stack', 'Monotonic Stack', 'Extend stack ordering to nearest-greater, nearest-smaller, and range-boundary problems.', 2),
    ('stacks-queues-and-heaps', 'monotonic-queue', 'Monotonic Queue', 'Maintain an ordered queue for efficient window extrema.', 3),
    ('stacks-queues-and-heaps', 'top-k-and-two-heaps', 'Top K and Two Heaps', 'Use priority queues for ranked selection and streaming median patterns.', 5),
    ('recursion-and-exhaustive-search', 'recursion-fundamentals', 'Recursion Fundamentals', 'Model repeated subproblems with explicit base cases and call-state reasoning.', 1),
    ('recursion-and-exhaustive-search', 'divide-and-conquer', 'Divide and Conquer', 'Split a problem into independent pieces and combine their results.', 2),
    ('sorting-and-ordering', 'sorting-fundamentals', 'Sorting Fundamentals', 'Compare sorting strategies by invariants, stability, time, and memory.', 1),
    ('sorting-and-ordering', 'merge-sort', 'Merge Sort', 'Apply divide and conquer to produce stable predictable sorting.', 2),
    ('sorting-and-ordering', 'quick-sort', 'Quick Sort', 'Partition around pivots and reason about average and worst-case behaviour.', 3),
    ('sorting-and-ordering', 'heap-sort', 'Heap Sort', 'Use heap structure to sort in place with predictable complexity.', 4),
    ('sorting-and-ordering', 'quickselect', 'Quickselect', 'Reuse partitioning to find order statistics without fully sorting.', 5),
    ('sorting-and-ordering', 'intervals', 'Intervals', 'Sort boundaries before merging, scheduling, and overlap analysis.', 6),
    ('trees-and-tries', 'depth-first-tree-traversal', 'Depth-First Tree Traversal', 'Turn recursive tree structure into preorder, inorder, and postorder traversal.', 2),
    ('trees-and-tries', 'breadth-first-tree-traversal', 'Breadth-First Tree Traversal', 'Use a queue to process trees level by level.', 3),
    ('trees-and-tries', 'binary-search-trees', 'Binary Search Trees', 'Combine tree structure with ordering for search, insertion, and validation.', 4),
    ('graph-algorithms', 'graph-traversal', 'Graph Traversal', 'Generalize depth-first and breadth-first traversal to cyclic networks.', 2),
    ('graph-algorithms', 'topological-sorting', 'Topological Sorting', 'Order dependency graphs and detect when a valid ordering is impossible.', 3),
    ('graph-algorithms', 'union-find', 'Union-Find', 'Maintain connected components efficiently as relationships are added.', 4),
    ('graph-algorithms', 'shortest-paths', 'Shortest Paths', 'Choose breadth-first search, Dijkstra, or Bellman-Ford by edge constraints.', 5),
    ('optimization-techniques', 'multidimensional-dynamic-programming', 'Multidimensional Dynamic Programming', 'Extend reusable state to grids, sequences, and decisions with multiple dimensions.', 3)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  parent.id,
  planned.key,
  planned.title,
  planned.description,
  'COMING_SOON',
  planned.position,
  'MATERIAL',
  null,
  null
from planned_topic planned
join track on track.key = 'algorithms'
join topic parent on parent.track_id = track.id and parent.key = planned.parent_key;
