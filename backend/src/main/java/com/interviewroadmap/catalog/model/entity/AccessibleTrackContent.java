package com.interviewroadmap.catalog.model.entity;

import java.util.List;

public record AccessibleTrackContent(String trackKey, List<AccessibleTopicContent> topics) {

  public AccessibleTrackContent {
    topics = List.copyOf(topics);
  }
}
