package com.interviewroadmap.identity.config;

import com.interviewroadmap.catalog.service.TrackLookupService;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import com.interviewroadmap.identity.service.TrackAccessService;
import com.interviewroadmap.identity.service.TrackGrantService;
import com.interviewroadmap.identity.service.UserAdministrationService;
import com.interviewroadmap.identity.service.UserRegistrationService;
import com.interviewroadmap.identity.service.mapper.UserResponseMapper;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
  UserRegistrationService userRegistrationService(
      @Value("${interview-roadmap.administrator-emails:}") List<String> administratorEmails,
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    return new UserRegistrationService(
        Set.copyOf(administratorEmails),
        userRepository,
        identityRepository,
        roleRepository,
        adminAuditLogRepository);
  }

  @Bean
  AccountAccessService accountAccessService(AppUserRepository userRepository) {
    return new AccountAccessService(userRepository);
  }

  @Bean
  UserAdministrationService userAdministrationService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    return new UserAdministrationService(userRepository, roleRepository, adminAuditLogRepository);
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
  TrackAccessService trackAccessService(
      TrackGrantRepository trackGrantRepository, Clock applicationClock) {
    return new TrackAccessService(trackGrantRepository, applicationClock);
  }

  @Bean
  GoogleLoginService googleLoginService(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRegistrationService userRegistrationService) {
    return new GoogleLoginServiceImpl(userRepository, identityRepository, userRegistrationService);
  }
}
