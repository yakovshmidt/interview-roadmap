create table topic_checkpoint_completion (
  user_id uuid not null references app_user (id) on delete cascade,
  topic_id uuid not null references topic (id) on delete cascade,
  checkpoint_key varchar(200) not null,
  completed_at timestamptz not null,
  primary key (user_id, topic_id, checkpoint_key),
  constraint topic_checkpoint_completion_key_check check (
    checkpoint_key ~ '^[a-z0-9]+([:-][a-z0-9]+)*$'
  )
);
