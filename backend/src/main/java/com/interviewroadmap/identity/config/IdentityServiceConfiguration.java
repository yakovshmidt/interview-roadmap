package com.interviewroadmap.identity.config;

import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.service.AccountAccessService;
import com.interviewroadmap.identity.service.GoogleLoginService;
import com.interviewroadmap.identity.service.GoogleLoginServiceImpl;
import com.interviewroadmap.identity.service.UserRegistrationService;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class IdentityServiceConfiguration {

  @Bean
  UserRegistrationService userRegistrationService(
      @Value("${interview-roadmap.administrator-emails:}") List<String> administratorEmails,
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    return new UserRegistrationService(
        Set.copyOf(administratorEmails),
        userRepository,
        identityRepository,
        roleRepository,
        accessRequestRepository,
        adminAuditLogRepository);
  }

  @Bean
  AccountAccessService accountAccessService(AppUserRepository userRepository) {
    return new AccountAccessService(userRepository);
  }

  @Bean
  GoogleLoginService googleLoginService(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRegistrationService userRegistrationService) {
    return new GoogleLoginServiceImpl(userRepository, identityRepository, userRegistrationService);
  }
}
