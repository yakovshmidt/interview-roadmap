package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.UserRoadmapNodePositionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRoadmapNodePositionRepository
    extends Repository<UserRoadmapNodePositionEntity, UserRoadmapNodePositionEntity.Key> {

  List<UserRoadmapNodePositionEntity> findAllByUserId(UUID userId);

  List<UserRoadmapNodePositionEntity> saveAll(Iterable<UserRoadmapNodePositionEntity> positions);

  @Modifying
  @Query("delete from UserRoadmapNodePositionEntity position where position.userId = :userId")
  void deleteAllByUserId(@Param("userId") UUID userId);
}
