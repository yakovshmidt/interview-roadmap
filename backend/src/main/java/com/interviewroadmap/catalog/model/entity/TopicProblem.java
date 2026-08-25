package com.interviewroadmap.catalog.model.entity;

import org.jspecify.annotations.Nullable;

public record TopicProblem(
    String id,
    int position,
    ContentRequirement requirement,
    String sourceGroup,
    String provider,
    String title,
    String url,
    @Nullable String note) {}
