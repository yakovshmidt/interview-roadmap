package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.AccessibleTopicContent;
import com.interviewroadmap.catalog.model.entity.AccessibleTrackContent;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.TopicKind;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import com.interviewroadmap.catalog.repository.TopicEntityRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class LearnerProgressCatalogService {

  private final LearnerTrackService learnerTrackService;
  private final TopicEntityRepository topicRepository;
  private final TopicContentService topicContentService;

  public LearnerProgressCatalogService(
      LearnerTrackService learnerTrackService,
      TopicEntityRepository topicRepository,
      TopicContentService topicContentService) {
    this.learnerTrackService = learnerTrackService;
    this.topicRepository = topicRepository;
    this.topicContentService = topicContentService;
  }

  @Transactional(readOnly = true)
  public List<AccessibleTrackContent> listAccessiblePublishedContent(UUID userId) {
    List<TrackEntity> tracks = learnerTrackService.findAccessibleTracks(userId);
    List<UUID> trackIds = tracks.stream().map(TrackEntity::id).toList();
    if (trackIds.isEmpty()) {
      return List.of();
    }

    Map<UUID, List<AccessibleTopicContent>> topicsByTrackId =
        topicRepository
            .findAllByTrack_IdInAndAvailabilityAndKind(
                trackIds, TrackAvailability.ACTIVE, TopicKind.MATERIAL)
            .stream()
            .collect(
                Collectors.groupingBy(
                    TopicEntity::trackId,
                    Collectors.mapping(
                        topic ->
                            new AccessibleTopicContent(
                                topic.id(),
                                topic.key(),
                                topicContentService.getContent(topic.contentReference())),
                        Collectors.toList())));

    return tracks.stream()
        .map(
            track ->
                new AccessibleTrackContent(
                    track.key(), topicsByTrackId.getOrDefault(track.id(), List.of())))
        .toList();
  }
}
