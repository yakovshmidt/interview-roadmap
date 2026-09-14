package com.interviewroadmap.identity.config;

import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.LocalCredentialRepository;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.security.PasswordOperationLimiter;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import com.interviewroadmap.identity.service.LocalCredentialService;
import com.interviewroadmap.identity.service.RoadmapIdentityService;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import com.interviewroadmap.identity.service.UserRegistrationService;
import com.interviewroadmap.identity.service.mapper.TrackGrantResponseMapper;
import com.interviewroadmap.identity.service.mapper.UserResponseMapper;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  Clock applicationClock() {
    return Clock.systemUTC();
  }

  @Bean
  UserResponseMapper userResponseMapper() {
    return new UserResponseMapper();
  }

  @Bean
  TrackGrantResponseMapper trackGrantResponseMapper() {
    return new TrackGrantResponseMapper();
  }

  @Bean
  UserRegistrationService userRegistrationService(
      @Value("${interview-roadmap.administrator-emails:}") List<String> administratorEmails,
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      ApplicationEventPublisher eventPublisher) {
    return new UserRegistrationService(
        Set.copyOf(administratorEmails),
        userRepository,
        identityRepository,
        roleRepository,
        adminAuditLogRepository,
        eventPublisher);
  }

  @Bean
  AccountAccessService accountAccessService(AppUserRepository userRepository) {
    return new AccountAccessService(userRepository);
  }

  @Bean
  UserAdministrationService userAdministrationService(
      AppUserRepository userRepository, UserRoleRepository roleRepository) {
    return new UserAdministrationService(userRepository, roleRepository);
  }

  @Bean
  TrackGrantService trackGrantService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      TrackGrantRepository trackGrantRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      TrackLookupService trackLookupService,
      Clock applicationClock) {
    return new TrackGrantService(
        userRepository,
        roleRepository,
        trackGrantRepository,
        adminAuditLogRepository,
        trackLookupService,
        applicationClock);
  }

  @Bean
  RoadmapIdentityService roadmapIdentityService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      TrackGrantRepository trackGrantRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    return new RoadmapIdentityService(
        userRepository, roleRepository, trackGrantRepository, adminAuditLogRepository);
  }

  @Bean
  GoogleLoginService googleLoginService(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRegistrationService userRegistrationService) {
    return new GoogleLoginServiceImpl(userRepository, identityRepository, userRegistrationService);
  }

  @Bean
  LocalCredentialService localCredentialService(
      AppUserRepository userRepository,
      LocalCredentialRepository credentialRepository,
      UserRoleRepository roleRepository,
      PasswordEncoder passwordEncoder,
      PasswordOperationLimiter passwordOperationLimiter,
      ApplicationEventPublisher eventPublisher,
      Clock applicationClock) {
    return new LocalCredentialService(
        userRepository,
        credentialRepository,
        roleRepository,
        passwordEncoder,
        passwordOperationLimiter,
        eventPublisher,
        applicationClock);
  }
}
