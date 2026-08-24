package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.Optional;

public final class TopicContentService {

  private final TopicContentRepository topicContentRepository;
  private final TopicContentVersionRepository topicContentVersionRepository;
  private final TopicContentValidator topicContentValidator;

  public TopicContentService(
      TopicContentRepository topicContentRepository,
      TopicContentVersionRepository topicContentVersionRepository,
      TopicContentValidator topicContentValidator) {
    this.topicContentRepository = topicContentRepository;
    this.topicContentVersionRepository = topicContentVersionRepository;
    this.topicContentValidator = topicContentValidator;
  }

  public Optional<TopicContent> findContent(String trackSlug, String topicSlug, int versionNumber) {
    topicContentValidator.validateLookup(trackSlug, topicSlug, versionNumber);
    return topicContentVersionRepository
        .findVersion(trackSlug, topicSlug, versionNumber)
        .map(this::getContent);
  }

  public TopicContent getContent(TopicContentVersion version) {
    topicContentValidator.validate(version);
    return topicContentRepository.findContent(version);
  }
}
