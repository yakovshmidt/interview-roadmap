package com.interviewroadmap.catalog.application;

public record TopicArticleReference(
    String trackSlug, String topicSlug, int version, String resourcePath, String manifestSha256) {}
