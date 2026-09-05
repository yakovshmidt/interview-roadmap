insert into track (key, title, availability, position)
values ('algorithms', 'Algorithms', 'ACTIVE', 1);

insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  'foundations',
  'Foundations',
  'Start with the problem-solving process and the complexity fundamentals used throughout the Algorithms track.',
  'ACTIVE',
  1,
  'SECTION',
  null,
  null
from track
where track.key = 'algorithms';

with topic_catalog (
  id, parent_key, key, title, description, availability, position, kind, resource_path,
  resource_sha256
) as (
  values
    (gen_random_uuid(), 'foundations', 'leetcode-problem-solving', 'How to Solve LeetCode Problems Effectively', 'Use a repeatable framework to understand, plan, code, debug, and review coding interview problems.', 'ACTIVE', 1, 'MATERIAL', 'curriculum/algorithms/leetcode-problem-solving/material.yaml', '23014e3a000686cacce2e5b6f1030a370c6872d81a85e45cc040818f54439087'),
    (gen_random_uuid(), 'foundations', 'time-complexity', 'Time Complexity and Big O Notation', 'Learn how algorithm runtime grows with input size using Big O, case analysis, and amortized complexity.', 'ACTIVE', 2, 'MATERIAL', 'curriculum/algorithms/time-complexity/material.yaml', '82d90546c4fbe630ea28607845db4909391192ec61e0e5372671220671dbef19'),
    (gen_random_uuid(), 'foundations', 'space-complexity', 'Space Complexity', 'Measure an algorithm''s memory usage and reason about auxiliary space and time-space trade-offs.', 'ACTIVE', 3, 'MATERIAL', 'curriculum/algorithms/space-complexity/material.yaml', '486a99868ba5b1a53ae7a3f5d396deb1367eadcad6d7dac799a199f2b03aa731'),
    (gen_random_uuid(), null, 'coding-mocks', 'Coding Mocks', 'Run realistic two-way coding mocks and practise both the interviewer and interviewee roles.', 'ACTIVE', 2, 'MATERIAL', 'curriculum/algorithms/coding-mocks/material.yaml', 'edc7790631a23f2b0e8319e055a39b395dbec7d51cf41f22a971376377084b32'),
    (gen_random_uuid(), null, 'arrays-and-lists', 'Arrays & Lists', 'Learn the trade-offs between arrays and linked lists before practising their common interview problems.', 'ACTIVE', 3, 'MATERIAL', 'curriculum/algorithms/arrays-and-lists/material.yaml', '7af51de185c76370dbefed636c850934adfa6c0d1555d76c44486fe4e8bfc92b'),
    (gen_random_uuid(), null, 'map', 'Map', 'Understand map implementations, their complexity, and the interview patterns built on key-value lookup.', 'ACTIVE', 4, 'MATERIAL', 'curriculum/algorithms/map/material.yaml', '54b9f013d287cbd95abf3e3a10bad51c2fddf8b1b29b78590c7be0a981e810a6'),
    (gen_random_uuid(), null, 'stack-and-queue', 'Stack and Queue', 'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.', 'ACTIVE', 5, 'MATERIAL', 'curriculum/algorithms/stack-and-queue/material.yaml', 'afe976851c8ddddb8a68e65f937b2e4f4912eaadc71f9c1c6c87eb48be895813'),
    (gen_random_uuid(), null, 'heap-priority-queue', 'Heap (Priority Queue)', 'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.', 'ACTIVE', 6, 'MATERIAL', 'curriculum/algorithms/heap-priority-queue/material.yaml', 'c73e8e617252ad51e8ed6b03ccddf6fd74ae9dd59a135305549b8eff2f280c83'),
    (gen_random_uuid(), null, 'trees', 'Trees', 'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.', 'ACTIVE', 7, 'MATERIAL', 'curriculum/algorithms/trees/material.yaml', '230a1585c9adf491878764e929dea3f472f54d3c30219943f9833e4915af7e55'),
    (gen_random_uuid(), null, 'graphs', 'Graphs', 'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.', 'ACTIVE', 8, 'MATERIAL', 'curriculum/algorithms/graphs/material.yaml', '4377edd7cb5044c9b7f79fe9edcf5e48b7ddabd434cfb19c8141acf435aca06e'),
    (gen_random_uuid(), null, 'tries', 'Tries (Prefix Trees)', 'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.', 'ACTIVE', 9, 'MATERIAL', 'curriculum/algorithms/tries/material.yaml', '9e77543aef3b4589db865c7694f075449f6379b4b8b677b9ec4ae40bf2b56876'),
    (gen_random_uuid(), null, 'strings', 'Strings', 'This topic is planned and will be added when its learning material is ready.', 'COMING_SOON', 10, 'MATERIAL', 'curriculum/algorithms/strings/material.yaml', '087f419ed7e2fe687ebf9c9cbc0a41e4b447cf4d426ba752d267a4597bc6ff63'),
    (gen_random_uuid(), null, 'backtracking', 'Backtracking', 'Explore choices systematically with choose, explore, unchoose, and early pruning.', 'ACTIVE', 11, 'MATERIAL', 'curriculum/algorithms/backtracking/material.yaml', 'd5d7c773e891926ea02723e115e60c588be5748860df532edcce3f0de405351d'),
    (gen_random_uuid(), null, 'greedy', 'Greedy', 'Recognize when locally optimal choices produce a globally optimal solution.', 'ACTIVE', 12, 'MATERIAL', 'curriculum/algorithms/greedy/material.yaml', 'b6490a37161bc6eefec062be192bfe9b597aa00d9924de6a0ae4cc5bd0ff6895'),
    (gen_random_uuid(), null, 'dynamic-programming', 'Dynamic Programming (optional)', 'Solve overlapping subproblems once and reuse their results across common dynamic-programming patterns.', 'ACTIVE', 13, 'MATERIAL', 'curriculum/algorithms/dynamic-programming/material.yaml', 'c2f8d120eeffda3d811ec70c727bf0d0113a619603359ab4156d5575a5dd8e56')
)
insert into topic (
  id, track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  catalogue_topic.id,
  algorithms_track.id,
  parent.id,
  catalogue_topic.key,
  catalogue_topic.title,
  catalogue_topic.description,
  catalogue_topic.availability,
  catalogue_topic.position,
  catalogue_topic.kind,
  catalogue_topic.resource_path,
  catalogue_topic.resource_sha256
from topic_catalog catalogue_topic
cross join track algorithms_track
left join topic parent
  on parent.track_id = algorithms_track.id and parent.key = catalogue_topic.parent_key
where algorithms_track.key = 'algorithms';
