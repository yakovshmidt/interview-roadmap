package com.interviewroadmap.catalog.model.entity;

public record TopicArticle(
    String trackKey,
    String topicKey,
    int version,
    String title,
    String summary,
    String articleMarkdown) {}
