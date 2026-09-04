package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import com.interviewroadmap.catalog.repository.TopicContentReferenceRepository;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.Optional;

public final class TopicContentService {

  private final TopicContentRepository topicContentRepository;
  private final TopicContentReferenceRepository topicContentReferenceRepository;
  private final TopicContentValidator topicContentValidator;

  public TopicContentService(
      TopicContentRepository topicContentRepository,
      TopicContentReferenceRepository topicContentReferenceRepository,
      TopicContentValidator topicContentValidator) {
    this.topicContentRepository = topicContentRepository;
    this.topicContentReferenceRepository = topicContentReferenceRepository;
    this.topicContentValidator = topicContentValidator;
  }

  public Optional<TopicContent> findContent(String trackKey, String topicKey) {
    topicContentValidator.validateLookup(trackKey, topicKey);
    return topicContentReferenceRepository
        .findByTrackKeyAndTopicKey(trackKey, topicKey)
        .map(this::getContent);
  }

  public TopicContent getContent(TopicContentReference reference) {
    topicContentValidator.validate(reference);
    return topicContentRepository.findContent(reference);
  }
}
