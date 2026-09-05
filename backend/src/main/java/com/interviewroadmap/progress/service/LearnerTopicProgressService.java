package com.interviewroadmap.progress.service;

import com.interviewroadmap.catalog.model.entity.AccessibleTopicContent;
import com.interviewroadmap.catalog.service.LearnerTopicContentService;
import com.interviewroadmap.progress.service.validator.TopicCheckpointCatalog;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class LearnerTopicProgressService {

  private final LearnerTopicContentService topicContentService;
  private final TopicProgressService topicProgressService;
  private final TopicCheckpointCatalog checkpointCatalog;

  public LearnerTopicProgressService(
      LearnerTopicContentService topicContentService,
      TopicProgressService topicProgressService,
      TopicCheckpointCatalog checkpointCatalog) {
    this.topicContentService = topicContentService;
    this.topicProgressService = topicProgressService;
    this.checkpointCatalog = checkpointCatalog;
  }

  @Transactional(readOnly = true)
  public Set<String> listCompletedCheckpointKeys(UUID userId, String trackKey, String topicKey) {
    AccessibleTopicContent topic = requireAccessibleTopic(userId, trackKey, topicKey);
    return topicProgressService.listCompletedCheckpointKeys(userId, topic.topicId()).stream()
        .filter(checkpointKey -> checkpointCatalog.contains(topic.content(), checkpointKey))
        .collect(Collectors.toUnmodifiableSet());
  }

  @Transactional
  public void markCompleted(UUID userId, String trackKey, String topicKey, String checkpointKey) {
    AccessibleTopicContent topic =
        requireAccessibleCheckpoint(userId, trackKey, topicKey, checkpointKey);
    topicProgressService.markCompleted(userId, topic.topicId(), checkpointKey);
  }

  @Transactional
  public void markIncomplete(UUID userId, String trackKey, String topicKey, String checkpointKey) {
    AccessibleTopicContent topic =
        requireAccessibleCheckpoint(userId, trackKey, topicKey, checkpointKey);
    topicProgressService.markIncomplete(userId, topic.topicId(), checkpointKey);
  }

  private AccessibleTopicContent requireAccessibleCheckpoint(
      UUID userId, String trackKey, String topicKey, String checkpointKey) {
    AccessibleTopicContent topic = requireAccessibleTopic(userId, trackKey, topicKey);
    if (!checkpointCatalog.contains(topic.content(), checkpointKey)) {
      throw new TopicProgressNotFoundException();
    }
    return topic;
  }

  private AccessibleTopicContent requireAccessibleTopic(
      UUID userId, String trackKey, String topicKey) {
    return topicContentService
        .findAccessibleTopic(userId, trackKey, topicKey)
        .orElseThrow(TopicProgressNotFoundException::new);
  }
}
