package com.interviewroadmap.progress.model;

import java.util.List;

public record ProgressSummary(int completedTopics, int totalTopics, List<TrackProgress> tracks) {

  public ProgressSummary {
    tracks = List.copyOf(tracks);
  }
}
