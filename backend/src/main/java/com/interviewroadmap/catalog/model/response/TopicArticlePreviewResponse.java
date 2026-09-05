package com.interviewroadmap.catalog.model.response;

public record TopicArticlePreviewResponse(
    String checkpointKey, String title, String summary, String markdown) {}
