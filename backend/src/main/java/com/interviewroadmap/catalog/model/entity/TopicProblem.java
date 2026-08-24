package com.interviewroadmap.catalog.model.entity;

public record TopicProblem(
    String id,
    int position,
    ContentRequirement requirement,
    String sourceGroup,
    String provider,
    String title,
    String url,
    String note) {}
