package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTerminalEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTerminalEdgeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RoadmapTemplateTerminalEdgeRepository
    extends Repository<RoadmapTemplateTerminalEdgeEntity, RoadmapTemplateTerminalEdgeId> {

  List<RoadmapTemplateTerminalEdgeEntity> findAllByTemplateId(UUID templateId);

  List<RoadmapTemplateTerminalEdgeEntity> saveAll(
      Iterable<RoadmapTemplateTerminalEdgeEntity> edges);

  void deleteAllByTemplateId(UUID templateId);
}
