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
      '6af8b7100006a818379cfa7ed6baf402a97b59f9236048d0166a6995f4601066'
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
      'a84d46a724e6d4b4cba0af866466d18e4f199b3d153339d742513589836fb015'
    ),
    (
      'stack-and-queue',
      'Stack and Queue',
      'Learn stacks, queues, deques, and the monotonic structures used in common interview patterns.',
      7,
      'curriculum/algorithms/stack-and-queue/v1/material.yaml',
      'd644752da0f253f60dbd82c843afbac5bdaacf7002e7d6d226a31edace1e72ee'
    ),
    (
      'heap-priority-queue',
      'Heap (Priority Queue)',
      'Use min-heaps and max-heaps to maintain priority and retrieve extreme values efficiently.',
      8,
      'curriculum/algorithms/heap-priority-queue/v1/material.yaml',
      '4e64fa8d190760e27f31c41bb49091a19724fdf32494a4e67433af3ae16ab4ac'
    ),
    (
      'trees',
      'Trees',
      'Explore tree structure, DFS and BFS traversals, binary search trees, and their complexity.',
      9,
      'curriculum/algorithms/trees/v1/material.yaml',
      'e8799d7d588112ee4e7fdffffe0d10585de6de01dc825bd74d6d06853bcbdaa1'
    ),
    (
      'graphs',
      'Graphs',
      'Represent and traverse graphs, find shortest paths, order dependencies, and detect cycles.',
      10,
      'curriculum/algorithms/graphs/v1/material.yaml',
      '41668dd648daffad37d534e325c309d1d341c0a1d64ea65efb44628fa25949b6'
    ),
    (
      'tries',
      'Tries (Prefix Trees)',
      'Build prefix trees for efficient word insertion, lookup, deletion, and prefix search.',
      11,
      'curriculum/algorithms/tries/v1/material.yaml',
      '10fc594a08afeb2af0415e06a482350d9e68503c6cdf1d03293a2b2ce5721cb5'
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
      '55659d8c3d0ad936e688a435395a031c69ea68f990a272262c750fb800c21676'
    ),
    (
      'greedy',
      'Greedy',
      'Recognize when locally optimal choices produce a globally optimal solution.',
      14,
      'curriculum/algorithms/greedy/v1/material.yaml',
      'd09df8fc915ceb6d8cc1d5c3cf524fba7c8103b0ae48dc438a96e90afea5c2a3'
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
