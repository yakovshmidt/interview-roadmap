package com.interviewroadmap.progress.model.response;

import java.util.List;

public record ProgressSummaryResponse(
    int completedTopics, int totalTopics, List<TrackProgressResponse> tracks) {}
