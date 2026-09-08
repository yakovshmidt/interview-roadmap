package com.interviewroadmap.catalog.model.response;

import com.interviewroadmap.catalog.model.entity.TopicKind;
import java.util.List;

public record TopicResponse(
    String key,
    String title,
    String summary,
    int position,
    TopicKind kind,
    TopicAvailabilityResponse availability,
    List<TopicResponse> children) {}
