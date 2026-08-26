with algorithms_track as (
  insert into learning_track (
    key, title, kind, availability, position, visible_in_selector
  ) values (
    'algorithms', 'Algorithms', 'CURRICULUM', 'ACTIVE', 1, true
  )
  returning id
), leetcode_problem_solving_module as (
  insert into learning_module (
    track_id, key, title, description, position
  )
  select
    id,
    'leetcode-problem-solving',
    'How to Solve LeetCode Problems Effectively',
    'Use a repeatable framework to understand, plan, code, debug, and review coding interview problems.',
    1
  from algorithms_track
  returning id
), arrays_and_lists_module as (
  insert into learning_module (
    track_id, key, title, description, position
  )
  select
    id,
    'arrays-and-lists',
    'Arrays & Lists',
    'Learn the trade-offs between arrays and linked lists before practising their common interview problems.',
    2
  from algorithms_track
  returning id
)
insert into learning_module_version (
  module_id, version_number, status, resource_path, resource_sha256
)
select
  id,
  1,
  'DRAFT',
  'curriculum/algorithms/leetcode-problem-solving/v1/material.yaml',
  'ec4ecb00130ee412be28ab99f03f5b4803e3eee05df582fc0fe645b31d772475'
from leetcode_problem_solving_module
union all
select
  id,
  1,
  'DRAFT',
  'curriculum/algorithms/arrays-and-lists/v1/material.yaml',
  'dce3fb7e867fbf91745927ff03166e1b82a41cbb9323d4b76a038e4ff5bab380'
from arrays_and_lists_module;
