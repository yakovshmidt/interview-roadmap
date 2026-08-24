package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;

public final class TopicContentService {

  private final TopicContentRepository topicContentRepository;
  private final TopicContentValidator topicContentValidator;

  public TopicContentService(
      TopicContentRepository topicContentRepository, TopicContentValidator topicContentValidator) {
    this.topicContentRepository = topicContentRepository;
    this.topicContentValidator = topicContentValidator;
  }

  public TopicArticle getArticle(TopicContentVersion version) {
    topicContentValidator.validate(version);
    return topicContentRepository.findArticle(version);
  }
}
