package com.interviewroadmap.catalog.config;

import com.interviewroadmap.catalog.mapper.TrackEntityMapper;
import com.interviewroadmap.catalog.repository.CurriculumAccessRepository;
import com.interviewroadmap.catalog.repository.TopicContentReferenceRepository;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TopicEntityRepository;
import com.interviewroadmap.catalog.repository.TrackAccessRepository;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.service.LearnerProgressCatalogService;
import com.interviewroadmap.catalog.service.LearnerTopicContentService;
import com.interviewroadmap.catalog.service.LearnerTrackService;
import com.interviewroadmap.catalog.service.TopicContentService;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.catalog.service.TrackService;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogServiceConfiguration {

  @Bean
  TrackEntityMapper trackEntityMapper() {
    return new TrackEntityMapper();
  }

  @Bean
  LearnerTrackService learnerTrackService(
      TrackAccessRepository trackAccessRepository,
      CurriculumAccessRepository curriculumAccessRepository,
      TrackEntityRepository trackEntityRepository,
      TopicEntityRepository topicEntityRepository,
      TrackEntityMapper trackEntityMapper) {
    return new LearnerTrackService(
        trackAccessRepository,
        curriculumAccessRepository,
        trackEntityRepository,
        topicEntityRepository,
        trackEntityMapper);
  }

  @Bean
  LearnerProgressCatalogService learnerProgressCatalogService(
      LearnerTrackService learnerTrackService,
      TopicEntityRepository topicEntityRepository,
      TopicContentService topicContentService) {
    return new LearnerProgressCatalogService(
        learnerTrackService, topicEntityRepository, topicContentService);
  }

  @Bean
  LearnerTopicContentService learnerTopicContentService(
      TrackAccessRepository trackAccessRepository,
      CurriculumAccessRepository curriculumAccessRepository,
      TrackEntityRepository trackEntityRepository,
      TopicEntityRepository topicEntityRepository,
      TopicContentService topicContentService,
      TopicContentValidator topicContentValidator) {
    return new LearnerTopicContentService(
        trackAccessRepository,
        curriculumAccessRepository,
        trackEntityRepository,
        topicEntityRepository,
        topicContentService,
        topicContentValidator);
  }

  @Bean
  TopicContentValidator topicContentValidator() {
    return new TopicContentValidator();
  }

  @Bean
  TrackService trackService(TrackRepository trackRepository) {
    return new TrackService(trackRepository);
  }

  @Bean
  TrackLookupService trackLookupService(TrackEntityRepository trackEntityRepository) {
    return new TrackLookupService(trackEntityRepository);
  }

  @Bean
  TopicContentService topicContentService(
      TopicContentRepository topicContentRepository,
      TopicContentReferenceRepository topicContentReferenceRepository,
      TopicContentValidator validator) {
    return new TopicContentService(
        topicContentRepository, topicContentReferenceRepository, validator);
  }
}
