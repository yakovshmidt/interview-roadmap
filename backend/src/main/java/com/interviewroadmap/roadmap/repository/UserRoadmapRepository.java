package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.UserRoadmapEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRoadmapRepository extends Repository<UserRoadmapEntity, UUID> {

  Optional<UserRoadmapEntity> findById(UUID userId);

  UserRoadmapEntity saveAndFlush(UserRoadmapEntity roadmap);

  @Modifying(flushAutomatically = true)
  @Query(
      """
      update UserRoadmapEntity roadmap
      set roadmap.version = roadmap.version + 1
      where roadmap.userId = :userId and roadmap.version = :expectedVersion
      """)
  int claimVersion(@Param("userId") UUID userId, @Param("expectedVersion") long expectedVersion);
}
