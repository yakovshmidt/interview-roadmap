package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.ExternalIdentityRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public class GoogleLoginServiceImpl implements GoogleLoginService {

  private final AppUserRepository userRepository;
  private final ExternalIdentityRepository identityRepository;
  private final UserRegistrationService userRegistrationService;

  public GoogleLoginServiceImpl(
      AppUserRepository userRepository,
      ExternalIdentityRepository identityRepository,
      UserRegistrationService userRegistrationService) {
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.userRegistrationService = userRegistrationService;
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
    if (userRepository.existsByEmailAndEmailVerified(identity.email(), true)) {
      throw new GoogleEmailAlreadyRegisteredException();
    }
    if (userRegistrationService.isAdministratorEmail(identity.email())) {
      return userRegistrationService.registerAdministrator(identity, authenticatedAt);
    }
    return userRegistrationService.registerUser(identity, authenticatedAt);
  }

  private AuthenticatedUser recordExistingLogin(
      ExternalIdentityEntity externalIdentity, GoogleIdentity identity, Instant authenticatedAt) {
    AppUserEntity user =
        userRepository
            .findById(externalIdentity.persistedUserId())
            .orElseThrow(() -> new IllegalStateException("External identity has no user"));
    if (user.recordLoginProfile(identity.displayName(), identity.avatarUrl(), authenticatedAt)) {
      if (user.email().equals(identity.email())
          || !userRepository.existsByEmailAndEmailVerified(identity.email(), true)) {
        user.setEmail(identity.email());
      }
      externalIdentity.recordLogin(identity.email());
      userRegistrationService.promoteAdministratorIfEligible(user, identity.email());
    }
    return new AuthenticatedUser(user.persistedId(), user.status());
  }
}
