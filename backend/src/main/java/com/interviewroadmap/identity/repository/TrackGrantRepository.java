package com.interviewroadmap.identity.repository;

import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TrackGrantRepository
    extends Repository<TrackGrantEntity, TrackGrantId>, TrackAccessRepository {

  @Override
  default List<UUID> findAccessibleTrackIds(UUID userId) {
    return findAllByUserIdAndStatus(userId, TrackGrantStatus.ACTIVE).stream()
        .map(TrackGrantEntity::trackId)
        .toList();
  }

  @Override
  default boolean hasAccessToTrack(UUID userId, UUID trackId) {
    return existsByUserIdAndTrackIdAndStatus(userId, trackId, TrackGrantStatus.ACTIVE);
  }

  List<TrackGrantEntity> findAllByUserIdAndStatus(UUID userId, TrackGrantStatus status);

  boolean existsByUserIdAndTrackIdAndStatus(UUID userId, UUID trackId, TrackGrantStatus status);

  Optional<TrackGrantEntity> findById(TrackGrantId id);

  TrackGrantEntity save(TrackGrantEntity grant);
}
