package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class UserRegistrationService {

  private final Set<String> administratorEmails;
  private final AppUserRepository userRepository;
  private final ExternalIdentityRepository identityRepository;
  private final UserRoleRepository roleRepository;
  private final AccessRequestRepository accessRequestRepository;
  private final AdminAuditLogRepository adminAuditLogRepository;

  public UserRegistrationService(
      Set<String> administratorEmails,
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    this.administratorEmails =
        administratorEmails.stream()
            .map(String::strip)
            .filter(email -> !email.isEmpty())
            .map(email -> email.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.roleRepository = roleRepository;
    this.accessRequestRepository = accessRequestRepository;
    this.adminAuditLogRepository = adminAuditLogRepository;
  }

  public boolean isAdministratorEmail(String verifiedEmail) {
    return administratorEmails.contains(verifiedEmail);
  }

  @Transactional
  public AuthenticatedUser registerPendingUser(GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        AppUserEntity.pending(
            identity.email(), identity.displayName(), identity.avatarUrl(), authenticatedAt);
    saveUserAndIdentity(user, identity);
    roleRepository.save(UserRoleEntity.user(user.persistedId()));
    accessRequestRepository.save(AccessRequestEntity.pending(user));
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
    adminAuditLogRepository.save(AdminAuditLogEntity.administratorCreated(user));
    return authenticatedUser(user);
  }

  @Transactional
  public void promotePendingAdministratorIfEligible(AppUserEntity user, String verifiedEmail) {
    if (user.status() != AppUserStatus.PENDING || !isAdministratorEmail(verifiedEmail)) {
      return;
    }
    roleRepository.save(UserRoleEntity.administrator(user.persistedId()));
    AccessRequestEntity accessRequest =
        accessRequestRepository
            .findByUser_IdAndStatus(user.persistedId(), AccessRequestStatus.PENDING)
            .orElseThrow(() -> new IllegalStateException("Pending user has no pending request"));
    user.activate();
    accessRequestRepository.delete(accessRequest);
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
