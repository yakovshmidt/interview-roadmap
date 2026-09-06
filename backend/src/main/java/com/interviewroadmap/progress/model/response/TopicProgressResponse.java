package com.interviewroadmap.progress.model.response;

import java.util.List;

public record TopicProgressResponse(
    List<String> completedCheckpointKeys, List<String> requiredCheckpointKeys) {}
