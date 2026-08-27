with module_catalog (
  key, title, description, position, resource_path, resource_sha256
) as (
  values
    (
      'leetcode-problem-solving',
      'How to Solve LeetCode Problems Effectively',
      'Use a repeatable framework to understand, plan, code, debug, and review coding interview problems.',
      1,
      'curriculum/algorithms/leetcode-problem-solving/v1/material.yaml',
      'ec4ecb00130ee412be28ab99f03f5b4803e3eee05df582fc0fe645b31d772475'
    ),
    (
      'time-complexity',
      'Time Complexity and Big O Notation',
      'Learn how algorithm runtime grows with input size using Big O, case analysis, and amortized complexity.',
      2,
      'curriculum/algorithms/time-complexity/v1/material.yaml',
      'e903e55cbfce800ba7f02b3188f34953c93c20f14ef5e6d43683a76f14aa36de'
    ),
    (
      'space-complexity',
      'Space Complexity',
      'Measure an algorithm''s memory usage and reason about auxiliary space and time-space trade-offs.',
      3,
      'curriculum/algorithms/space-complexity/v1/material.yaml',
      'b60b29caa20ee05f74d7f9519c0301db5e4d32d10bd3b4d08e13f370d4935afd'
    ),
    (
      'coding-mocks',
      'Coding Mocks',
      'Run realistic two-way coding mocks and practise both the interviewer and interviewee roles.',
      4,
      'curriculum/algorithms/coding-mocks/v1/material.yaml',
      '40eb92b71d76555a1035e57fab20a1b6de8b0229a04e94be435c3ceadf34a70a'
    ),
    (
      'arrays-and-lists',
      'Arrays & Lists',
      'Learn the trade-offs between arrays and linked lists before practising their common interview problems.',
      5,
      'curriculum/algorithms/arrays-and-lists/v1/material.yaml',
      'dce3fb7e867fbf91745927ff03166e1b82a41cbb9323d4b76a038e4ff5bab380'
    ),
    (
      'map',
      'Map',
      'Understand map implementations, their complexity, and the interview patterns built on key-value lookup.',
      6,
      'curriculum/algorithms/map/v1/material.yaml',
      '50c9c9dd41b691a5d5397b80703a83414b26b7f11aed9c7e69da09fc47a1c885'
    ),
    (
      'stack-and-queue',
      'Stack and Queue',
      'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.',
      7,
      'curriculum/algorithms/stack-and-queue/v1/material.yaml',
      '1a8ad3c00eed277496ad4d981b92fbbffa39d315c9df6ce9c9b1ac974d69c71c'
    ),
    (
      'heap-priority-queue',
      'Heap (Priority Queue)',
      'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.',
      8,
      'curriculum/algorithms/heap-priority-queue/v1/material.yaml',
      '0e32fc1de4796e6719e895a66f502504ea4c6bb485317b571105eab3d47a5c62'
    ),
    (
      'trees',
      'Trees',
      'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.',
      9,
      'curriculum/algorithms/trees/v1/material.yaml',
      '0a7a421befaf75aede2cc68e6aa96cad7876f0e17e8273075007569c3b8ba281'
    ),
    (
      'graphs',
      'Graphs',
      'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.',
      10,
      'curriculum/algorithms/graphs/v1/material.yaml',
      '635ff3602fa2e493d2727e1efc53ffa498096a755562a1b289e473817efd3042'
    ),
    (
      'tries',
      'Tries (Prefix Trees)',
      'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.',
      11,
      'curriculum/algorithms/tries/v1/material.yaml',
      '8b0d9933e8a1923aff88da032d81a4fe75634a8bf12e6fd1dcce9b8467c23b8a'
    ),
    (
      'strings',
      'Strings',
      'This topic is planned and will be added when its learning material is ready.',
      12,
      'curriculum/algorithms/strings/v1/material.yaml',
      'b039768978d5ece323233c60c05a06d2eea87dcec8002f3d75355bf875c19050'
    ),
    (
      'backtracking',
      'Backtracking',
      'Explore choices systematically with choose, explore, unchoose, and early pruning.',
      13,
      'curriculum/algorithms/backtracking/v1/material.yaml',
      '000a6a6c9c8cba24acc91b50f7b2a5e711aecfbe1d39e478c8f58e1e74787375'
    ),
    (
      'greedy',
      'Greedy',
      'Recognize when locally optimal choices produce a globally optimal solution.',
      14,
      'curriculum/algorithms/greedy/v1/material.yaml',
      '06409334e9320193e4110828e8e31ae9f4e2e73675c3744fe0b44ad2960767a6'
    ),
    (
      'dynamic-programming',
      'Dynamic Programming (optional)',
      'Solve overlapping subproblems once and reuse their results across common dynamic-programming patterns.',
      15,
      'curriculum/algorithms/dynamic-programming/v1/material.yaml',
      '2ef20ed637075958b3bf647df1bca546474e8b44bb8d61f87972b195f4863b06'
    )
), algorithms_track as (
  insert into learning_track (
    key, title, kind, availability, position, visible_in_selector
  ) values (
    'algorithms', 'Algorithms', 'CURRICULUM', 'ACTIVE', 1, true
  )
  returning id
), algorithm_modules as (
  insert into learning_module (
    track_id, key, title, description, position
  )
  select
    algorithms_track.id,
    module_catalog.key,
    module_catalog.title,
    module_catalog.description,
    module_catalog.position
  from algorithms_track
  cross join module_catalog
  returning id, key
)
insert into learning_module_version (
  module_id, version_number, status, resource_path, resource_sha256
)
select
  algorithm_modules.id,
  1,
  'DRAFT',
  module_catalog.resource_path,
  module_catalog.resource_sha256
from algorithm_modules
join module_catalog using (key);
