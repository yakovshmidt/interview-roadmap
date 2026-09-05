package com.interviewroadmap.catalog.model.entity;

public record TopicArticle(
    String checkpointKey,
    String trackKey,
    String topicKey,
    String title,
    String summary,
    String articleMarkdown) {}
