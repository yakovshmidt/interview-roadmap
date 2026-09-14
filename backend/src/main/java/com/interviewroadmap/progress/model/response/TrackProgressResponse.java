package com.interviewroadmap.progress.model.response;

import java.util.List;

public record TrackProgressResponse(
    String trackKey,
    int completedTopics,
    int totalTopics,
    List<TopicProgressSummaryResponse> topics) {}
