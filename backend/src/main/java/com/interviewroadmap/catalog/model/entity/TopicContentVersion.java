package com.interviewroadmap.catalog.model.entity;

public record TopicContentVersion(
    String trackSlug,
    String topicSlug,
    int version,
    String contentReference,
    String contentSha256) {}
