package com.interviewroadmap.catalog.model.response;

public record TopicResourcePreviewResponse(
    String id,
    int position,
    String requirement,
    String completionPolicy,
    String title,
    String url) {}
