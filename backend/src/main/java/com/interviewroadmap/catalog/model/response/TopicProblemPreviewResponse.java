package com.interviewroadmap.catalog.model.response;

import org.jspecify.annotations.Nullable;

public record TopicProblemPreviewResponse(
    String id,
    int position,
    String requirement,
    String sourceGroup,
    String provider,
    String title,
    String url,
    @Nullable String note) {}
