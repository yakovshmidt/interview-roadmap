package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;

public interface TopicContentRepository {

  TopicArticle findArticle(TopicContentVersion version);
}
