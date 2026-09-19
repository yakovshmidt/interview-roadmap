package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateEdgeEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateEdgeId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RoadmapTemplateEdgeRepository
    extends Repository<RoadmapTemplateEdgeEntity, RoadmapTemplateEdgeId> {

  List<RoadmapTemplateEdgeEntity> findAllByTemplateId(UUID templateId);

  List<RoadmapTemplateEdgeEntity> saveAll(Iterable<RoadmapTemplateEdgeEntity> edges);

  void deleteAllByTemplateId(UUID templateId);
}
