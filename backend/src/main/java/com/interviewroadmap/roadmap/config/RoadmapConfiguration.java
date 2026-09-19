package com.interviewroadmap.roadmap.config;

import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.roadmap.mapper.RoadmapResponseMapper;
import com.interviewroadmap.roadmap.mapper.RoadmapTemplateResponseMapper;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateEdgeRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateTerminalEdgeRepository;
import com.interviewroadmap.roadmap.repository.RoadmapTemplateTrackRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapEdgeRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapNodePositionRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapRepository;
import com.interviewroadmap.roadmap.repository.UserRoadmapTerminalEdgeRepository;
import com.interviewroadmap.roadmap.service.RoadmapTemplateService;
import com.interviewroadmap.roadmap.service.UserRoadmapService;
import com.interviewroadmap.shared.event.UserRegisteredEvent;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration
class RoadmapConfiguration {

  @Bean
  UserRegistrationRoadmapInitializer userRegistrationRoadmapInitializer(
      UserRoadmapService roadmapService) {
    return new UserRegistrationRoadmapInitializer(roadmapService);
  }

  @Bean
  RoadmapResponseMapper roadmapResponseMapper() {
    return new RoadmapResponseMapper();
  }

  @Bean
  RoadmapTemplateResponseMapper roadmapTemplateResponseMapper() {
    return new RoadmapTemplateResponseMapper();
  }

  @Bean
  UserRoadmapService userRoadmapService(
      RoadmapIdentityService identityService,
      TrackLookupService trackLookupService,
      UserRoadmapEdgeRepository edgeRepository,
      UserRoadmapNodePositionRepository positionRepository,
      UserRoadmapTerminalEdgeRepository terminalEdgeRepository,
      UserRoadmapRepository roadmapRepository) {
    return new UserRoadmapService(
        identityService,
        trackLookupService,
        edgeRepository,
        positionRepository,
        terminalEdgeRepository,
        roadmapRepository);
  }

  @Bean
  RoadmapTemplateService roadmapTemplateService(
      RoadmapIdentityService identityService,
      TrackGrantService trackGrantService,
      TrackLookupService trackLookupService,
      UserRoadmapService userRoadmapService,
      RoadmapTemplateRepository templateRepository,
      RoadmapTemplateTrackRepository templateTrackRepository,
      RoadmapTemplateEdgeRepository templateEdgeRepository,
      RoadmapTemplateTerminalEdgeRepository templateTerminalRepository,
      Clock clock) {
    return new RoadmapTemplateService(
        identityService,
        trackGrantService,
        trackLookupService,
        userRoadmapService,
        templateRepository,
        templateTrackRepository,
        templateEdgeRepository,
        templateTerminalRepository,
        clock);
  }
}

class UserRegistrationRoadmapInitializer {

  private final UserRoadmapService roadmapService;

  UserRegistrationRoadmapInitializer(UserRoadmapService roadmapService) {
    this.roadmapService = roadmapService;
  }

  @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
  void initialize(UserRegisteredEvent event) {
    roadmapService.initializeDefault(event.userId());
  }
}
