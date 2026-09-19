package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTrackEntity;
import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateTrackId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface RoadmapTemplateTrackRepository
    extends Repository<RoadmapTemplateTrackEntity, RoadmapTemplateTrackId> {

  List<RoadmapTemplateTrackEntity> findAllByTemplateId(UUID templateId);

  List<RoadmapTemplateTrackEntity> saveAll(Iterable<RoadmapTemplateTrackEntity> tracks);

  void deleteAllByTemplateId(UUID templateId);
}
