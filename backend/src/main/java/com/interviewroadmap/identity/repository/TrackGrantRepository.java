package com.interviewroadmap.identity.repository;

import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface TrackGrantRepository
    extends Repository<TrackGrantEntity, TrackGrantId>, TrackAccessRepository {

  @Override
  @Query(
      """
      select grant.trackId
      from TrackGrantEntity grant, AppUserEntity user
      where grant.userId = :userId
        and grant.status = com.interviewroadmap.identity.model.entity.TrackGrantStatus.ACTIVE
        and user.id = grant.userId
        and user.status = com.interviewroadmap.identity.model.entity.AppUserStatus.ACTIVE
      """)
  List<UUID> findAccessibleTrackIds(@Param("userId") UUID userId);

  Optional<TrackGrantEntity> findById(TrackGrantId id);

  TrackGrantEntity save(TrackGrantEntity grant);
}
