package com.interviewroadmap.catalog.service;

import com.interviewroadmap.catalog.model.entity.AccessibleTopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicKind;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.repository.CurriculumAccessRepository;
import com.interviewroadmap.catalog.repository.TopicEntityRepository;
import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class LearnerTopicContentService {

  private final TrackAccessRepository trackAccessRepository;
  private final CurriculumAccessRepository curriculumAccessRepository;
  private final TrackEntityRepository trackRepository;
  private final TopicEntityRepository topicRepository;
  private final TopicContentService topicContentService;
  private final TopicContentValidator topicContentValidator;

  public LearnerTopicContentService(
      TrackAccessRepository trackAccessRepository,
      CurriculumAccessRepository curriculumAccessRepository,
      TrackEntityRepository trackRepository,
      TopicEntityRepository topicRepository,
      TopicContentService topicContentService,
      TopicContentValidator topicContentValidator) {
    this.trackAccessRepository = trackAccessRepository;
    this.curriculumAccessRepository = curriculumAccessRepository;
    this.trackRepository = trackRepository;
    this.topicRepository = topicRepository;
    this.topicContentService = topicContentService;
    this.topicContentValidator = topicContentValidator;
  }

  @Transactional(readOnly = true)
  public Optional<TopicContent> findAccessibleContent(
      UUID userId, String trackKey, String topicKey) {
    return findAccessibleTopic(userId, trackKey, topicKey).map(AccessibleTopicContent::content);
  }

  @Transactional(readOnly = true)
  public Optional<AccessibleTopicContent> findAccessibleTopic(
      UUID userId, String trackKey, String topicKey) {
    topicContentValidator.validateLookup(trackKey, topicKey);
    return trackRepository
        .findByKeyAndAvailability(trackKey, TrackAvailability.ACTIVE)
        .filter(
            track ->
                curriculumAccessRepository.hasAdministratorAccess(userId)
                    || trackAccessRepository.hasAccessToTrack(userId, track.id()))
        .flatMap(
            track ->
                topicRepository.findByTrack_IdAndKeyAndAvailabilityAndKind(
                    track.id(), topicKey, TrackAvailability.ACTIVE, TopicKind.MATERIAL))
        .map(
            topic ->
                new AccessibleTopicContent(
                    topic.id(),
                    topic.key(),
                    topicContentService.getContent(topic.contentReference())));
  }
}
