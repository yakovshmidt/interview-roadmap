package com.interviewroadmap.shared.observability.config;

import com.interviewroadmap.shared.observability.HttpRequestObservabilityFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration
class ObservabilityConfiguration {

  @Bean
  HttpRequestObservabilityFilter httpRequestObservabilityFilter() {
    return new HttpRequestObservabilityFilter();
  }

  @Bean
  FilterRegistrationBean<HttpRequestObservabilityFilter> httpRequestObservabilityFilterRegistration(
      HttpRequestObservabilityFilter filter) {
    FilterRegistrationBean<HttpRequestObservabilityFilter> registration =
        new FilterRegistrationBean<>(filter);
    registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
    return registration;
  }
}
