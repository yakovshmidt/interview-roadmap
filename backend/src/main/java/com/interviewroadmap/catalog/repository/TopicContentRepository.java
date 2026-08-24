package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;

public interface TopicContentRepository {

  TopicContent findContent(TopicContentVersion version);
}
