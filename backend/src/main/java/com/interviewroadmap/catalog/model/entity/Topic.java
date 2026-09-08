package com.interviewroadmap.catalog.model.entity;

import java.util.List;

public record Topic(
    String key,
    String title,
    String summary,
    int position,
    TopicKind kind,
    TrackAvailability availability,
    List<Topic> children) {}
