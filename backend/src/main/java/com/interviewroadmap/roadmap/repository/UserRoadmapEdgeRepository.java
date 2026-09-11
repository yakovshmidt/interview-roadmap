package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.UserRoadmapEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapEdgeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRoadmapEdgeRepository
    extends Repository<UserRoadmapEdgeEntity, UserRoadmapEdgeId> {

  List<UserRoadmapEdgeEntity> findAllByUserId(UUID userId);

  @Modifying
  @Query("delete from UserRoadmapEdgeEntity edge where edge.userId = :userId")
  int deleteAllByUserId(@Param("userId") UUID userId);

  List<UserRoadmapEdgeEntity> saveAll(Iterable<UserRoadmapEdgeEntity> edges);
}
