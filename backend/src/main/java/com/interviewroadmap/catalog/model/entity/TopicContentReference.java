package com.interviewroadmap.catalog.model.entity;

public record TopicContentReference(
    String trackKey, String topicKey, String contentReference, String contentSha256) {}
