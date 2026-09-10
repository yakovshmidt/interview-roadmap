package com.interviewroadmap.roadmap.mapper;

import com.interviewroadmap.roadmap.model.RoadmapEdge;
import com.interviewroadmap.roadmap.model.response.RoadmapEdgeResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;
import java.util.List;

public class RoadmapResponseMapper {

  public RoadmapResponse toResponse(List<RoadmapEdge> edges) {
    return new RoadmapResponse(
        edges.stream()
            .map(edge -> new RoadmapEdgeResponse(edge.fromTrackKey(), edge.toTrackKey()))
            .toList());
  }
}
