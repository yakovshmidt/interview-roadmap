package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.service.validator.AdministratorEmailAllowlist;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public class GoogleLoginServiceImpl implements GoogleLoginService {

  private final AppUserRepository userRepository;
  private final ExternalIdentityRepository identityRepository;
  private final UserRoleRepository roleRepository;
  private final AccessRequestRepository accessRequestRepository;
  private final AdminAuditLogRepository adminAuditLogRepository;
  private final AdministratorEmailAllowlist administratorEmailAllowlist;

  public GoogleLoginServiceImpl(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      AdministratorEmailAllowlist administratorEmailAllowlist) {
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.roleRepository = roleRepository;
    this.accessRequestRepository = accessRequestRepository;
    this.adminAuditLogRepository = adminAuditLogRepository;
    this.administratorEmailAllowlist = administratorEmailAllowlist;
  }

  @Override
  @Transactional
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    Optional<ExternalIdentityEntity> existingIdentity =
        identityRepository.findByProviderAndIssuerAndSubject(
            ExternalIdentityProvider.GOOGLE, identity.issuer(), identity.subject());

    if (existingIdentity.isPresent()) {
      return recordExistingLogin(existingIdentity.get(), identity, authenticatedAt);
    }
    if (userRepository.existsByEmail(identity.email())) {
      throw new GoogleEmailAlreadyRegisteredException();
    }
    if (administratorEmailAllowlist.contains(identity.email())) {
      return createAdministrator(identity, authenticatedAt);
    }
    return createPending(identity, authenticatedAt);
  }

  private AuthenticatedUser recordExistingLogin(
      ExternalIdentityEntity externalIdentity, GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        userRepository
            .findByIdForUpdate(externalIdentity.persistedUserId())
            .orElseThrow(() -> new IllegalStateException("External identity has no user"));
    if (user.recordLoginProfile(identity.displayName(), identity.avatarUrl(), authenticatedAt)) {
      if (user.email().equals(identity.email())
          || !userRepository.existsByEmail(identity.email())) {
        user.setEmail(identity.email());
      }
      externalIdentity.recordLogin(identity.email());
      activateAdministratorIfEligible(user, identity.email());
    }
    return new AuthenticatedUser(user.persistedId(), user.status());
  }

  private AuthenticatedUser createPending(GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        userRepository.save(
            AppUserEntity.pending(
                identity.email(), identity.displayName(), identity.avatarUrl(), authenticatedAt));
    identityRepository.save(
        ExternalIdentityEntity.google(
            user, identity.issuer(), identity.subject(), identity.email()));
    roleRepository.save(UserRoleEntity.user(user.persistedId()));
    accessRequestRepository.save(AccessRequestEntity.pending(user));
    return new AuthenticatedUser(user.persistedId(), user.status());
  }

  private AuthenticatedUser createAdministrator(GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        userRepository.save(
            AppUserEntity.active(
                identity.email(), identity.displayName(), identity.avatarUrl(), authenticatedAt));
    identityRepository.save(
        ExternalIdentityEntity.google(
            user, identity.issuer(), identity.subject(), identity.email()));
    roleRepository.save(UserRoleEntity.administrator(user.persistedId()));
    adminAuditLogRepository.save(AdminAuditLogEntity.administratorCreated(user));
    return new AuthenticatedUser(user.persistedId(), user.status());
  }

  private void activateAdministratorIfEligible(AppUserEntity user, String verifiedEmail) {
    if (user.status() != AppUserStatus.PENDING
        || !administratorEmailAllowlist.contains(verifiedEmail)) {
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
}
