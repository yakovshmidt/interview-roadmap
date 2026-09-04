package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import com.interviewroadmap.catalog.repository.TopicEntityRepository;
import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class LearnerTrackService {

  private final TrackAccessRepository trackAccessRepository;
  private final TrackEntityRepository trackRepository;
  private final TopicEntityRepository topicRepository;

  public LearnerTrackService(
      TrackAccessRepository trackAccessRepository,
      TrackEntityRepository trackRepository,
      TopicEntityRepository topicRepository) {
    this.trackAccessRepository = trackAccessRepository;
    this.trackRepository = trackRepository;
    this.topicRepository = topicRepository;
  }

  @Transactional(readOnly = true)
  public List<Track> listAccessibleTracks(UUID userId) {
    List<UUID> trackIds = trackAccessRepository.findAccessibleTrackIds(userId);
    if (trackIds.isEmpty()) {
      return List.of();
    }

    List<TrackEntity> tracks =
        trackRepository.findAllByIdInAndAvailabilityOrderByPositionAsc(
            trackIds, TrackAvailability.ACTIVE);
    List<UUID> activeTrackIds = tracks.stream().map(TrackEntity::id).toList();
    if (activeTrackIds.isEmpty()) {
      return List.of();
    }
    Map<UUID, List<Topic>> topicsByTrackId =
        topicRepository
            .findAllByTrackIdsAndAvailability(activeTrackIds, TrackAvailability.ACTIVE)
            .stream()
            .collect(
                Collectors.groupingBy(
                    TopicEntity::trackId, Collectors.mapping(this::toTopic, Collectors.toList())));

    return tracks.stream()
        .map(
            track ->
                new Track(
                    track.key(),
                    track.title(),
                    topicsByTrackId.getOrDefault(track.id(), List.of())))
        .toList();
  }

  private Topic toTopic(TopicEntity topic) {
    return new Topic(topic.key(), topic.title(), topic.description(), topic.position());
  }
}
