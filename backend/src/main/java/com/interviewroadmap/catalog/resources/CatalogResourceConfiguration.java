package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.application.TopicArticleCatalog;
import com.interviewroadmap.catalog.application.TrackCatalog;
import com.interviewroadmap.catalog.resources.validator.CurriculumResourceValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogResourceConfiguration {

  @Bean
  ClasspathCurriculumReader curriculumReader() {
    return new ClasspathCurriculumReader(
        CatalogResourceConfiguration.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));
  }

  @Bean
  CurriculumResourceValidator curriculumResourceValidator() {
    return new CurriculumResourceValidator();
  }

  @Bean
  TrackCatalog trackCatalog(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    return new ClasspathTrackCatalog(reader, validator);
  }

  @Bean
  TopicArticleCatalog topicArticleCatalog(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    return new ClasspathTopicArticleCatalog(reader, validator);
  }
}
