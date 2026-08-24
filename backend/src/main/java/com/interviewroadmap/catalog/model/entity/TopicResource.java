package com.interviewroadmap.catalog.model.entity;

public record TopicResource(
    String id,
    int position,
    ContentRequirement requirement,
    String completionPolicy,
    String title,
    String url) {}
