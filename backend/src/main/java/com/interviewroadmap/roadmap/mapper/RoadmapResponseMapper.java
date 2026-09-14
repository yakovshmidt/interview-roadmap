package com.interviewroadmap.roadmap.mapper;

import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.response.RoadmapEdgeResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;

public class RoadmapResponseMapper {

  public RoadmapResponse toResponse(RoadmapGraph graph) {
    return new RoadmapResponse(
        graph.version(),
        graph.edges().stream()
            .map(edge -> new RoadmapEdgeResponse(edge.fromTrackKey(), edge.toTrackKey()))
            .toList());
  }
}
