package com.interviewroadmap.progress.service;

import com.interviewroadmap.progress.model.entity.TopicCheckpointCompletionEntity;
import com.interviewroadmap.progress.model.entity.TopicCheckpointCompletionId;
import com.interviewroadmap.progress.repository.TopicCheckpointCompletionRepository;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

public class TopicProgressService {

  private static final int MAX_CHECKPOINT_KEY_LENGTH = 200;
  private static final Pattern CHECKPOINT_KEY = Pattern.compile("[a-z0-9]+(?:(?:-|:)[a-z0-9]+)*");

  private final TopicCheckpointCompletionRepository completionRepository;
  private final Clock clock;

  public TopicProgressService(
      TopicCheckpointCompletionRepository completionRepository, Clock clock) {
    this.completionRepository = completionRepository;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public Set<String> listCompletedCheckpointKeys(UUID userId, UUID topicId) {
    return completionRepository.findAllByUserIdAndTopicId(userId, topicId).stream()
        .map(TopicCheckpointCompletionEntity::checkpointKey)
        .collect(Collectors.toUnmodifiableSet());
  }

  @Transactional
  public void markCompleted(UUID userId, UUID topicId, @Nullable String checkpointKey) {
    validateCheckpointKey(checkpointKey);
    TopicCheckpointCompletionId completionId =
        new TopicCheckpointCompletionId(userId, topicId, checkpointKey);
    if (completionRepository.existsById(completionId)) {
      return;
    }

    completionRepository.save(
        TopicCheckpointCompletionEntity.completed(userId, topicId, checkpointKey, clock.instant()));
  }

  @Transactional
  public void markIncomplete(UUID userId, UUID topicId, @Nullable String checkpointKey) {
    validateCheckpointKey(checkpointKey);
    TopicCheckpointCompletionId completionId =
        new TopicCheckpointCompletionId(userId, topicId, checkpointKey);
    if (!completionRepository.existsById(completionId)) {
      return;
    }

    completionRepository.deleteById(completionId);
  }

  private static void validateCheckpointKey(@Nullable String checkpointKey) {
    if (checkpointKey == null
        || checkpointKey.length() > MAX_CHECKPOINT_KEY_LENGTH
        || !CHECKPOINT_KEY.matcher(checkpointKey).matches()) {
      throw new InvalidTopicCheckpointKeyException();
    }
  }
}
