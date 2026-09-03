package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import com.interviewroadmap.identity.model.entity.TrackGrantStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface TrackGrantRepository extends Repository<TrackGrantEntity, TrackGrantId> {

  Optional<TrackGrantEntity> findById(TrackGrantId id);

  @Query(
      """
      select (count(grant) > 0)
      from TrackGrantEntity grant
      where grant.userId = :userId
        and grant.trackId = :trackId
        and grant.status = :status
        and (grant.expiresAt is null or grant.expiresAt > :at)
      """)
  boolean existsActiveAt(
      @Param("userId") UUID userId,
      @Param("trackId") UUID trackId,
      @Param("status") TrackGrantStatus status,
      @Param("at") Instant at);

  TrackGrantEntity save(TrackGrantEntity grant);
}
