package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.mapper.TrackEntityMapper;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import com.interviewroadmap.catalog.repository.CurriculumAccessRepository;
import com.interviewroadmap.catalog.repository.TopicEntityRepository;
import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class LearnerTrackService {

  private final TrackAccessRepository trackAccessRepository;
  private final CurriculumAccessRepository curriculumAccessRepository;
  private final TrackEntityRepository trackRepository;
  private final TopicEntityRepository topicRepository;
  private final TrackEntityMapper trackMapper;

  public LearnerTrackService(
      TrackAccessRepository trackAccessRepository,
      CurriculumAccessRepository curriculumAccessRepository,
      TrackEntityRepository trackRepository,
      TopicEntityRepository topicRepository,
      TrackEntityMapper trackMapper) {
    this.trackAccessRepository = trackAccessRepository;
    this.curriculumAccessRepository = curriculumAccessRepository;
    this.trackRepository = trackRepository;
    this.topicRepository = topicRepository;
    this.trackMapper = trackMapper;
  }

  @Transactional(readOnly = true)
  public List<Track> listAccessibleTracks(UUID userId) {
    List<TrackEntity> tracks = findAccessibleTracks(userId);
    List<UUID> activeTrackIds = tracks.stream().map(TrackEntity::id).toList();
    if (activeTrackIds.isEmpty()) {
      return List.of();
    }
    Map<UUID, List<TopicEntity>> topicsByTrackId =
        topicRepository
            .findAllByTrack_IdInAndAvailabilityInOrderByTrack_PositionAscPositionAsc(
                activeTrackIds, List.of(TrackAvailability.ACTIVE, TrackAvailability.COMING_SOON))
            .stream()
            .collect(Collectors.groupingBy(TopicEntity::trackId));

    return tracks.stream()
        .map(
            track ->
                trackMapper.toTrack(track, topicsByTrackId.getOrDefault(track.id(), List.of())))
        .toList();
  }

  List<TrackEntity> findAccessibleTracks(UUID userId) {
    if (curriculumAccessRepository.hasAdministratorAccess(userId)) {
      Set<UUID> excludedTrackIds =
          Set.copyOf(trackAccessRepository.findPersonalRoadmapExcludedTrackIds(userId));
      return trackRepository
          .findAllByAvailabilityOrderByPositionAsc(TrackAvailability.ACTIVE)
          .stream()
          .filter(track -> !excludedTrackIds.contains(track.id()))
          .toList();
    }

    List<UUID> trackIds = trackAccessRepository.findAccessibleTrackIds(userId);
    if (trackIds.isEmpty()) {
      return List.of();
    }
    return trackRepository.findAllByIdInAndAvailabilityOrderByPositionAsc(
        trackIds, TrackAvailability.ACTIVE);
  }
}
