package com.interviewroadmap.catalog.config;

import com.interviewroadmap.catalog.repository.TopicContentReferenceRepository;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.TrackEntityRepository;
import com.interviewroadmap.catalog.repository.TrackRepository;
import com.interviewroadmap.catalog.service.TopicContentService;
import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.catalog.service.TrackService;
import com.interviewroadmap.catalog.validator.TopicContentValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogServiceConfiguration {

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
