package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.shared.event.UserRegisteredEvent;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

public class UserRegistrationService {

  private final Set<String> administratorEmails;
  private final AppUserRepository userRepository;
  private final ExternalIdentityRepository identityRepository;
  private final UserRoleRepository roleRepository;
  private final AdminAuditLogRepository adminAuditLogRepository;
  private final ApplicationEventPublisher eventPublisher;

  public UserRegistrationService(
      Set<String> administratorEmails,
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      ApplicationEventPublisher eventPublisher) {
    this.administratorEmails =
        administratorEmails.stream()
            .map(String::strip)
            .filter(email -> !email.isEmpty())
            .map(email -> email.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.roleRepository = roleRepository;
    this.adminAuditLogRepository = adminAuditLogRepository;
    this.eventPublisher = eventPublisher;
  }

  public boolean isAdministratorEmail(String verifiedEmail) {
    return administratorEmails.contains(verifiedEmail);
  }

  @Transactional
  public AuthenticatedUser registerUser(GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        AppUserEntity.active(
            identity.email(), identity.displayName(), identity.avatarUrl(), authenticatedAt);
    saveUserAndIdentity(user, identity);
    roleRepository.save(UserRoleEntity.user(user.persistedId()));
    eventPublisher.publishEvent(new UserRegisteredEvent(user.persistedId()));
    return authenticatedUser(user);
  }

  @Transactional
  public AuthenticatedUser registerAdministrator(GoogleIdentity identity, Instant authenticatedAt) {
    if (!isAdministratorEmail(identity.email())) {
      throw new IllegalArgumentException("Email is not configured for administrator bootstrap");
    }
    AppUserEntity user =
        AppUserEntity.active(
            identity.email(), identity.displayName(), identity.avatarUrl(), authenticatedAt);
    saveUserAndIdentity(user, identity);
    roleRepository.save(UserRoleEntity.administrator(user.persistedId()));
    eventPublisher.publishEvent(new UserRegisteredEvent(user.persistedId()));
    adminAuditLogRepository.save(AdminAuditLogEntity.administratorCreated(user));
    return authenticatedUser(user);
  }

  @Transactional
  public void promoteAdministratorIfEligible(AppUserEntity user, String verifiedEmail) {
    if (user.status() != AppUserStatus.ACTIVE
        || !isAdministratorEmail(verifiedEmail)
        || roleRepository.existsByUserIdAndRole(user.persistedId(), UserRole.ADMIN)) {
      return;
    }
    roleRepository.save(UserRoleEntity.administrator(user.persistedId()));
    adminAuditLogRepository.save(AdminAuditLogEntity.administratorPromoted(user));
  }

  private void saveUserAndIdentity(AppUserEntity user, GoogleIdentity identity) {
    userRepository.save(user);
    identityRepository.save(
        ExternalIdentityEntity.google(
            user, identity.issuer(), identity.subject(), identity.email()));
  }

  private static AuthenticatedUser authenticatedUser(AppUserEntity user) {
    return new AuthenticatedUser(user.persistedId(), user.status());
  }
}
