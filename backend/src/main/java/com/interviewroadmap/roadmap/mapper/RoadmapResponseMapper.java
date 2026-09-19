package com.interviewroadmap.roadmap.mapper;

import com.interviewroadmap.roadmap.model.RoadmapGraph;
import com.interviewroadmap.roadmap.model.response.RoadmapEdgeResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapNodePositionResponse;
import com.interviewroadmap.roadmap.model.response.RoadmapResponse;

public class RoadmapResponseMapper {

  public RoadmapResponse toResponse(RoadmapGraph graph) {
    return new RoadmapResponse(
        graph.version(),
        graph.edges().stream()
            .map(edge -> new RoadmapEdgeResponse(edge.fromTrackKey(), edge.toTrackKey()))
            .toList(),
        graph.nodes().stream()
            .map(node -> new RoadmapNodePositionResponse(node.trackKey(), node.x(), node.y()))
            .toList(),
        graph.startTrackKeys(),
        graph.endTrackKeys());
  }
}
