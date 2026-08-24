package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.application.PublicTrackCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogResourceConfiguration {

  @Bean
  PublicTrackCatalog publicTrackCatalog() {
    return new ClasspathPublicTrackCatalog(
        CatalogResourceConfiguration.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));
  }
}
