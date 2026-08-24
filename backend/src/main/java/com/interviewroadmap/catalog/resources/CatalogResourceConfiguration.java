package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CatalogResourceConfiguration {

  @Bean
  ClasspathTrackCatalog trackCatalog() {
    return new ClasspathTrackCatalog(
        CatalogResourceConfiguration.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));
  }
}
