package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.UserRoadmapTerminalEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.UserRoadmapTerminalEdgeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRoadmapTerminalEdgeRepository
    extends Repository<UserRoadmapTerminalEdgeEntity, UserRoadmapTerminalEdgeId> {
  List<UserRoadmapTerminalEdgeEntity> findAllByUserId(UUID userId);

  List<UserRoadmapTerminalEdgeEntity> saveAll(
      Iterable<UserRoadmapTerminalEdgeEntity> terminalEdges);

  @Modifying
  @Query("delete from UserRoadmapTerminalEdgeEntity edge where edge.userId = :userId")
  void deleteAllByUserId(@Param("userId") UUID userId);
}
