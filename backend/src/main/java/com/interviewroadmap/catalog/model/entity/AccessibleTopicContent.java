package com.interviewroadmap.catalog.model.entity;

import java.util.UUID;

public record AccessibleTopicContent(UUID topicId, String topicKey, TopicContent content) {}
