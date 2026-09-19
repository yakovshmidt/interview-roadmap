package com.interviewroadmap.roadmap.mapper;

import com.interviewroadmap.roadmap.model.RoadmapTemplate;
import com.interviewroadmap.roadmap.model.response.RoadmapEdgeResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapNodePositionResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapTemplateListResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapTemplateResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapTemplateSummaryResponse;
import java.util.List;

public final class RoadmapTemplateResponseMapper {

  public RoadmapTemplateListResponse toListResponse(List<RoadmapTemplate> templates) {
    return new RoadmapTemplateListResponse(
        templates.stream()
            .map(
                template ->
                    new RoadmapTemplateSummaryResponse(
                        template.id(),
                        template.name(),
                        template.description(),
                        template.version(),
                        template.trackKeys().size()))
            .toList());
  }

  public RoadmapTemplateResponse toResponse(RoadmapTemplate template) {
    return new RoadmapTemplateResponse(
        template.id(),
        template.name(),
        template.description(),
        template.version(),
        template.trackKeys(),
        template.edges().stream()
            .map(edge -> new RoadmapEdgeResponse(edge.fromTrackKey(), edge.toTrackKey()))
            .toList(),
        template.nodes().stream()
            .map(node -> new RoadmapNodePositionResponse(node.trackKey(), node.x(), node.y()))
            .toList(),
        template.startTrackKeys(),
        template.endTrackKeys());
  }
}
