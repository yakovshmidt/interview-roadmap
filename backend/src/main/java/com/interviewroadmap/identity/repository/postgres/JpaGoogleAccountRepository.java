package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.GoogleAccountRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class JpaGoogleAccountRepository implements GoogleAccountRepository {

  private final JpaAppUserRepository userRepository;
  private final JpaExternalIdentityRepository identityRepository;
  private final JpaUserRoleRepository roleRepository;
  private final JpaAccessRequestRepository accessRequestRepository;

  JpaGoogleAccountRepository(
      JpaAppUserRepository userRepository,
      JpaExternalIdentityRepository identityRepository,
      JpaUserRoleRepository roleRepository,
      JpaAccessRequestRepository accessRequestRepository) {
    this.userRepository = userRepository;
    this.identityRepository = identityRepository;
    this.roleRepository = roleRepository;
    this.accessRequestRepository = accessRequestRepository;
  }

  @Override
  public void lock(GoogleIdentity identity) {
    identityRepository.lock(lockKey(identity));
    identityRepository.lock(emailLockKey(identity.email()));
  }

  @Override
  public Optional<AuthenticatedUser> findAndRecordLogin(
      GoogleIdentity identity, Instant authenticatedAt) {
    return identityRepository
        .find(ExternalIdentityProvider.GOOGLE, identity.issuer(), identity.subject())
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

  @Override
  public boolean emailExists(String email) {
    return userRepository.existsByEmail(email);
  }

  @Override
  public AuthenticatedUser createPending(GoogleIdentity identity, Instant authenticatedAt) {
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

  private static String lockKey(GoogleIdentity identity) {
    return "GOOGLE:%d:%s:%d:%s"
        .formatted(
            identity.issuer().length(),
            identity.issuer(),
            identity.subject().length(),
            identity.subject());
  }

  private static String emailLockKey(String email) {
    return "EMAIL:%d:%s".formatted(email.length(), email);
  }
}
