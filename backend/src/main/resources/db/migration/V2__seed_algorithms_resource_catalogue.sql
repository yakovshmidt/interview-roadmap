-- [jooq ignore start]
with algorithms_track as (
  insert into learning_track (
    key, title, kind, availability, position, visible_in_selector
  ) values (
    'algorithms', 'Algorithms', 'CURRICULUM', 'ACTIVE', 1, true
  )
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
    1
  from algorithms_track
  returning id
)
insert into learning_module_revision (
  module_id, revision_number, status, resource_path, resource_sha256
)
select
  id,
  1,
  'DRAFT',
  'curriculum/algorithms/arrays-and-lists/v1/material.yaml',
  'dce3fb7e867fbf91745927ff03166e1b82a41cbb9323d4b76a038e4ff5bab380'
from arrays_and_lists_module;
-- [jooq ignore stop]
