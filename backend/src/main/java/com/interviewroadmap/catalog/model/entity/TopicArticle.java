package com.interviewroadmap.catalog.model.entity;

public record TopicArticle(
    String trackSlug,
    String topicSlug,
    int version,
    String title,
    String summary,
    String articleMarkdown,
    String outroMarkdown) {}
