package com.interviewroadmap.releases.config;

import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.TrackAccessService;
import com.interviewroadmap.releases.repository.ContentReleaseRepository;
import com.interviewroadmap.releases.repository.ReleaseAssignmentRepository;
import com.interviewroadmap.releases.service.ReleaseAssignmentService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReleaseServiceConfiguration {

  @Bean
  ReleaseAssignmentService releaseAssignmentService(
      ContentReleaseRepository releaseRepository,
      ReleaseAssignmentRepository assignmentRepository,
      AccountAccessService accountAccessService,
      TrackAccessService trackAccessService,
      Clock applicationClock) {
    return new ReleaseAssignmentService(
        releaseRepository,
        assignmentRepository,
        accountAccessService,
        trackAccessService,
        applicationClock);
  }
}
