package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.LocalCredentialEntity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.LocalCredentialRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.identity.security.PasswordOperationLimiter;
import com.interviewroadmap.shared.event.UserRegisteredEvent;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

public class LocalCredentialService {

  private final AppUserRepository userRepository;
  private final LocalCredentialRepository credentialRepository;
  private final UserRoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;
  private final Clock clock;
  private final PasswordOperationLimiter passwordOperationLimiter;
  private final String dummyPasswordHash;

  public LocalCredentialService(
      AppUserRepository userRepository,
      LocalCredentialRepository credentialRepository,
      UserRoleRepository roleRepository,
      PasswordEncoder passwordEncoder,
      PasswordOperationLimiter passwordOperationLimiter,
      ApplicationEventPublisher eventPublisher,
      Clock clock) {
    this.userRepository = userRepository;
    this.credentialRepository = credentialRepository;
    this.roleRepository = roleRepository;
    this.passwordEncoder = passwordEncoder;
    this.passwordOperationLimiter = passwordOperationLimiter;
    this.eventPublisher = eventPublisher;
    this.clock = clock;
    this.dummyPasswordHash = passwordEncoder.encode("not-a-real-user-password");
  }

  @Transactional
  public void register(String username, String email, String password) {
    String normalizedUsername = normalize(username);
    String normalizedEmail = normalize(email);
    if (credentialRepository.existsByUsername(normalizedUsername)
        || userRepository.existsByEmailAndEmailVerified(normalizedEmail, false)) {
      throw new LocalCredentialRegistrationConflictException();
    }

    AppUserEntity user = AppUserEntity.local(normalizedEmail, username.strip());
    userRepository.save(user);
    credentialRepository.save(
        LocalCredentialEntity.create(
            user.persistedId(),
            normalizedUsername,
            passwordOperationLimiter.execute(() -> passwordEncoder.encode(password))));
    roleRepository.save(UserRoleEntity.user(user.persistedId()));
    eventPublisher.publishEvent(new UserRegisteredEvent(user.persistedId()));
  }

  @Transactional
  public LocalAuthentication authenticate(String identifier, String password) {
    String normalizedIdentifier = normalize(identifier);
    Optional<LocalCredentialEntity> credential = findCredential(normalizedIdentifier);
    String storedHash =
        credential.map(LocalCredentialEntity::passwordHash).orElse(dummyPasswordHash);
    boolean passwordMatches =
        passwordOperationLimiter.execute(() -> passwordEncoder.matches(password, storedHash));
    if (!passwordMatches || credential.isEmpty()) {
      throw new BadCredentialsException("Invalid username or password");
    }

    LocalCredentialEntity matchedCredential = credential.orElseThrow();
    AppUserEntity user =
        userRepository
            .findById(matchedCredential.userId())
            .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    userRepository.recordLogin(user.persistedId(), clock.instant());
    return new LocalAuthentication(
        new AuthenticatedUser(user.persistedId(), user.status()), matchedCredential.username());
  }

  private Optional<LocalCredentialEntity> findCredential(String identifier) {
    if (!identifier.contains("@")) {
      return credentialRepository.findByUsername(identifier);
    }
    return userRepository
        .findByEmailAndEmailVerified(identifier, false)
        .flatMap(user -> credentialRepository.findByUserId(user.persistedId()));
  }

  private static String normalize(String value) {
    return value.strip().toLowerCase(Locale.ROOT);
  }

  public record LocalAuthentication(AuthenticatedUser user, String username) {}
}
