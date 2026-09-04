with topic_catalog (
  key, title, description, availability, position, resource_path, resource_sha256
) as (
  values
    ('leetcode-problem-solving', 'How to Solve LeetCode Problems Effectively', 'Use a repeatable framework to understand, plan, code, debug, and review coding interview problems.', 'ACTIVE', 1, 'curriculum/algorithms/leetcode-problem-solving/material.yaml', '23014e3a000686cacce2e5b6f1030a370c6872d81a85e45cc040818f54439087'),
    ('time-complexity', 'Time Complexity and Big O Notation', 'Learn how algorithm runtime grows with input size using Big O, case analysis, and amortized complexity.', 'ACTIVE', 2, 'curriculum/algorithms/time-complexity/material.yaml', '82d90546c4fbe630ea28607845db4909391192ec61e0e5372671220671dbef19'),
    ('space-complexity', 'Space Complexity', 'Measure an algorithm''s memory usage and reason about auxiliary space and time-space trade-offs.', 'ACTIVE', 3, 'curriculum/algorithms/space-complexity/material.yaml', '486a99868ba5b1a53ae7a3f5d396deb1367eadcad6d7dac799a199f2b03aa731'),
    ('coding-mocks', 'Coding Mocks', 'Run realistic two-way coding mocks and practise both the interviewer and interviewee roles.', 'ACTIVE', 4, 'curriculum/algorithms/coding-mocks/material.yaml', 'edc7790631a23f2b0e8319e055a39b395dbec7d51cf41f22a971376377084b32'),
    ('arrays-and-lists', 'Arrays & Lists', 'Learn the trade-offs between arrays and linked lists before practising their common interview problems.', 'ACTIVE', 5, 'curriculum/algorithms/arrays-and-lists/material.yaml', '7af51de185c76370dbefed636c850934adfa6c0d1555d76c44486fe4e8bfc92b'),
    ('map', 'Map', 'Understand map implementations, their complexity, and the interview patterns built on key-value lookup.', 'ACTIVE', 6, 'curriculum/algorithms/map/material.yaml', '54b9f013d287cbd95abf3e3a10bad51c2fddf8b1b29b78590c7be0a981e810a6'),
    ('stack-and-queue', 'Stack and Queue', 'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.', 'ACTIVE', 7, 'curriculum/algorithms/stack-and-queue/material.yaml', 'afe976851c8ddddb8a68e65f937b2e4f4912eaadc71f9c1c6c87eb48be895813'),
    ('heap-priority-queue', 'Heap (Priority Queue)', 'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.', 'ACTIVE', 8, 'curriculum/algorithms/heap-priority-queue/material.yaml', 'c73e8e617252ad51e8ed6b03ccddf6fd74ae9dd59a135305549b8eff2f280c83'),
    ('trees', 'Trees', 'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.', 'ACTIVE', 9, 'curriculum/algorithms/trees/material.yaml', '230a1585c9adf491878764e929dea3f472f54d3c30219943f9833e4915af7e55'),
    ('graphs', 'Graphs', 'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.', 'ACTIVE', 10, 'curriculum/algorithms/graphs/material.yaml', '4377edd7cb5044c9b7f79fe9edcf5e48b7ddabd434cfb19c8141acf435aca06e'),
    ('tries', 'Tries (Prefix Trees)', 'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.', 'ACTIVE', 11, 'curriculum/algorithms/tries/material.yaml', '9e77543aef3b4589db865c7694f075449f6379b4b8b677b9ec4ae40bf2b56876'),
    ('strings', 'Strings', 'This topic is planned and will be added when its learning material is ready.', 'COMING_SOON', 12, 'curriculum/algorithms/strings/material.yaml', '087f419ed7e2fe687ebf9c9cbc0a41e4b447cf4d426ba752d267a4597bc6ff63'),
    ('backtracking', 'Backtracking', 'Explore choices systematically with choose, explore, unchoose, and early pruning.', 'ACTIVE', 13, 'curriculum/algorithms/backtracking/material.yaml', 'd5d7c773e891926ea02723e115e60c588be5748860df532edcce3f0de405351d'),
    ('greedy', 'Greedy', 'Recognize when locally optimal choices produce a globally optimal solution.', 'ACTIVE', 14, 'curriculum/algorithms/greedy/material.yaml', 'b6490a37161bc6eefec062be192bfe9b597aa00d9924de6a0ae4cc5bd0ff6895'),
    ('dynamic-programming', 'Dynamic Programming (optional)', 'Solve overlapping subproblems once and reuse their results across common dynamic-programming patterns.', 'ACTIVE', 15, 'curriculum/algorithms/dynamic-programming/material.yaml', 'c2f8d120eeffda3d811ec70c727bf0d0113a619603359ab4156d5575a5dd8e56')
), algorithms_track as (
  insert into track (key, title, availability, position)
  values ('algorithms', 'Algorithms', 'ACTIVE', 1)
  returning id
)
insert into topic (
  track_id, key, title, description, availability, position, resource_path, resource_sha256
)
select
  algorithms_track.id,
  topic_catalog.key,
  topic_catalog.title,
  topic_catalog.description,
  topic_catalog.availability,
  topic_catalog.position,
  topic_catalog.resource_path,
  topic_catalog.resource_sha256
from algorithms_track
cross join topic_catalog;
