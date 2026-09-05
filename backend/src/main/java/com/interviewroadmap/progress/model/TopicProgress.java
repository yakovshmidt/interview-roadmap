package com.interviewroadmap.progress.model;

import java.util.Set;

public record TopicProgress(
    Set<String> completedCheckpointKeys, Set<String> requiredCheckpointKeys) {}
