package com.interviewroadmap.identity.repository;

import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface TrackGrantRepository
    extends Repository<TrackGrantEntity, TrackGrantId>, TrackAccessRepository {

  @Override
  default List<UUID> findAccessibleTrackIds(UUID userId) {
    return findAllByUserIdAndStatus(userId, TrackGrantStatus.ACTIVE).stream()
        .map(TrackGrantEntity::trackId)
        .toList();
  }

  @Override
  default List<UUID> findPersonalRoadmapExcludedTrackIds(UUID userId) {
    return findAllByUserIdAndStatus(userId, TrackGrantStatus.REVOKED).stream()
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

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      value =
          """
          insert into track_grant (
            user_id, track_id, status, granted_by, granted_at, revoked_at
          ) values (
            :userId, :trackId, 'REVOKED', :administratorId, :changedAt, :changedAt
          )
          on conflict (user_id, track_id) do update
          set status = 'REVOKED',
              revoked_at = excluded.revoked_at
          where track_grant.status <> 'REVOKED'
          """,
      nativeQuery = true)
  int excludeFromPersonalRoadmap(
      @Param("userId") UUID userId,
      @Param("trackId") UUID trackId,
      @Param("administratorId") UUID administratorId,
      @Param("changedAt") Instant changedAt);
}
