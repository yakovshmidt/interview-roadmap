package com.interviewroadmap.catalog.model.entity;

public record TopicContentVersion(
    String trackKey, String topicKey, int version, String contentReference, String contentSha256) {}
