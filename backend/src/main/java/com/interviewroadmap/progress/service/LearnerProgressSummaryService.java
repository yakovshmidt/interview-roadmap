package com.interviewroadmap.progress.service;

import com.interviewroadmap.catalog.model.entity.AccessibleTopicContent;
import com.interviewroadmap.catalog.model.entity.AccessibleTrackContent;
import com.interviewroadmap.catalog.service.LearnerProgressCatalogService;
import com.interviewroadmap.progress.model.ProgressSummary;
import com.interviewroadmap.progress.model.TopicProgressState;
import com.interviewroadmap.progress.model.TopicProgressSummary;
import com.interviewroadmap.progress.model.TrackProgress;
import com.interviewroadmap.progress.model.entity.TopicCheckpointCompletionEntity;
import com.interviewroadmap.progress.repository.TopicCheckpointCompletionRepository;
import com.interviewroadmap.progress.service.validator.TopicCheckpointCatalog;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class LearnerProgressSummaryService {

  private final LearnerProgressCatalogService catalogService;
  private final TopicCheckpointCompletionRepository completionRepository;
  private final TopicCheckpointCatalog checkpointCatalog;

  public LearnerProgressSummaryService(
      LearnerProgressCatalogService catalogService,
      TopicCheckpointCompletionRepository completionRepository,
      TopicCheckpointCatalog checkpointCatalog) {
    this.catalogService = catalogService;
    this.completionRepository = completionRepository;
    this.checkpointCatalog = checkpointCatalog;
  }

  @Transactional(readOnly = true)
  public ProgressSummary getSummary(UUID userId) {
    List<AccessibleTrackContent> tracks = catalogService.listAccessiblePublishedContent(userId);
    List<UUID> topicIds =
        tracks.stream()
            .flatMap(track -> track.topics().stream())
            .map(AccessibleTopicContent::topicId)
            .toList();
    Map<UUID, Set<String>> completedKeysByTopicId = listCompletedKeys(userId, topicIds);
    List<TrackProgress> trackProgress =
        tracks.stream().map(track -> summarizeTrack(track, completedKeysByTopicId)).toList();
    return new ProgressSummary(
        trackProgress.stream().mapToInt(TrackProgress::completedTopics).sum(),
        trackProgress.stream().mapToInt(TrackProgress::totalTopics).sum(),
        trackProgress);
  }

  private Map<UUID, Set<String>> listCompletedKeys(UUID userId, Collection<UUID> topicIds) {
    if (topicIds.isEmpty()) {
      return Map.of();
    }
    return completionRepository.findAllByUserIdAndTopicIdIn(userId, topicIds).stream()
        .collect(
            Collectors.groupingBy(
                TopicCheckpointCompletionEntity::topicId,
                Collectors.mapping(
                    TopicCheckpointCompletionEntity::checkpointKey,
                    Collectors.toUnmodifiableSet())));
  }

  private TrackProgress summarizeTrack(
      AccessibleTrackContent track, Map<UUID, Set<String>> completedKeysByTopicId) {
    List<TopicProgressSummary> topics =
        track.topics().stream()
            .map(
                topic ->
                    new TopicProgressSummary(
                        topic.topicKey(), progressState(topic, completedKeysByTopicId)))
            .toList();
    int completedTopics =
        (int)
            topics.stream().filter(topic -> topic.state() == TopicProgressState.COMPLETED).count();
    return new TrackProgress(track.trackKey(), completedTopics, topics.size(), topics);
  }

  private TopicProgressState progressState(
      AccessibleTopicContent topic, Map<UUID, Set<String>> completedKeysByTopicId) {
    Set<String> requiredKeys = checkpointCatalog.requiredKeys(topic.content());
    Set<String> completedKeys =
        completedKeysByTopicId.getOrDefault(topic.topicId(), Set.of()).stream()
            .filter(checkpointKey -> checkpointCatalog.contains(topic.content(), checkpointKey))
            .collect(Collectors.toUnmodifiableSet());
    if (!requiredKeys.isEmpty() && completedKeys.containsAll(requiredKeys)) {
      return TopicProgressState.COMPLETED;
    }
    return completedKeys.isEmpty()
        ? TopicProgressState.NOT_STARTED
        : TopicProgressState.IN_PROGRESS;
  }
}
