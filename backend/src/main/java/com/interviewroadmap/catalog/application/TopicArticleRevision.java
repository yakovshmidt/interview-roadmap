package com.interviewroadmap.catalog.application;

public record TopicArticleRevision(
    String trackSlug,
    String topicSlug,
    int version,
    String contentReference,
    String contentSha256) {}
