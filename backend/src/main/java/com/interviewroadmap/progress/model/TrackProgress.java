package com.interviewroadmap.progress.model;

import java.util.List;

public record TrackProgress(
    String trackKey, int completedTopics, int totalTopics, List<TopicProgressSummary> topics) {

  public TrackProgress {
    topics = List.copyOf(topics);
  }
}
