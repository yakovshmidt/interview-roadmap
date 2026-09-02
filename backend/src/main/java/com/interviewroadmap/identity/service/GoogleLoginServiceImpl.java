package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public class GoogleLoginServiceImpl implements GoogleLoginService {

  private final AppUserRepository userRepository;
  private final ExternalIdentityRepository identityRepository;
  private final UserRoleRepository roleRepository;
  private final AccessRequestRepository accessRequestRepository;

  public GoogleLoginServiceImpl(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRoleRepository roleRepository,
      AccessRequestRepository accessRequestRepository) {
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.roleRepository = roleRepository;
    this.accessRequestRepository = accessRequestRepository;
  }

  @Override
  @Transactional
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    return findExistingUserAndRecordLogin(identity, authenticatedAt)
        .orElseGet(
            () -> {
              if (userRepository.existsByEmail(identity.email())) {
                throw new GoogleEmailAlreadyRegisteredException();
              }
              return createPending(identity, authenticatedAt);
            });
  }

  private Optional<AuthenticatedUser> findExistingUserAndRecordLogin(
      GoogleIdentity identity, Instant authenticatedAt) {
    return identityRepository
        .findByProviderAndIssuerAndSubject(
            ExternalIdentityProvider.GOOGLE, identity.issuer(), identity.subject())
        .map(
            externalIdentity -> {
              AppUserEntity user = externalIdentity.user();
              if (user.recordLoginProfile(
                  identity.displayName(), identity.avatarUrl(), authenticatedAt)) {
                if (user.email().equals(identity.email())
                    || !userRepository.existsByEmail(identity.email())) {
                  user.changeEmail(identity.email());
                }
                externalIdentity.recordLogin(identity.email());
              }
              return new AuthenticatedUser(user.persistedId(), user.status());
            });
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
}
