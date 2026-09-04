package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentReference;

public interface TopicContentRepository {

  TopicContent findContent(TopicContentReference reference);
}
