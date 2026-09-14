package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.LocalCredentialEntity;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.LocalCredentialRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import com.interviewroadmap.shared.event.UserRegisteredEvent;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

public class LocalCredentialService {

  private static final String DUMMY_PASSWORD_HASH =
      "$2a$12$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36BItZrKfNAw7B1Pj3T7nAi";

  private final AppUserRepository userRepository;
  private final LocalCredentialRepository credentialRepository;
  private final UserRoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;
  private final Clock clock;

  public LocalCredentialService(
      AppUserRepository userRepository,
      LocalCredentialRepository credentialRepository,
      UserRoleRepository roleRepository,
      PasswordEncoder passwordEncoder,
      ApplicationEventPublisher eventPublisher,
      Clock clock) {
    this.userRepository = userRepository;
    this.credentialRepository = credentialRepository;
    this.roleRepository = roleRepository;
    this.passwordEncoder = passwordEncoder;
    this.eventPublisher = eventPublisher;
    this.clock = clock;
  }

  @Transactional
  public void register(String username, String email, String password) {
    String normalizedUsername = normalize(username);
    String normalizedEmail = normalize(email);
    if (credentialRepository.existsByUsername(normalizedUsername)
        || userRepository.existsByEmail(normalizedEmail)) {
      throw new LocalCredentialRegistrationConflictException();
    }

    AppUserEntity user =
        AppUserEntity.active(normalizedEmail, username.strip(), null, clock.instant());
    userRepository.save(user);
    credentialRepository.save(
        LocalCredentialEntity.create(
            user.persistedId(), normalizedUsername, passwordEncoder.encode(password)));
    roleRepository.save(UserRoleEntity.user(user.persistedId()));
    eventPublisher.publishEvent(new UserRegisteredEvent(user.persistedId()));
  }

  @Transactional(readOnly = true)
  public LocalAuthentication authenticate(String identifier, String password) {
    String normalizedIdentifier = normalize(identifier);
    Optional<LocalCredentialEntity> credential = findCredential(normalizedIdentifier);
    String storedHash =
        credential.map(LocalCredentialEntity::passwordHash).orElse(DUMMY_PASSWORD_HASH);
    if (!passwordEncoder.matches(password, storedHash) || credential.isEmpty()) {
      throw new BadCredentialsException("Invalid username or password");
    }

    LocalCredentialEntity matchedCredential = credential.orElseThrow();
    AppUserEntity user =
        userRepository
            .findById(matchedCredential.userId())
            .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    return new LocalAuthentication(
        new AuthenticatedUser(user.persistedId(), user.status()), matchedCredential.username());
  }

  private Optional<LocalCredentialEntity> findCredential(String identifier) {
    if (!identifier.contains("@")) {
      return credentialRepository.findByUsername(identifier);
    }
    return userRepository
        .findByEmail(identifier)
        .flatMap(user -> credentialRepository.findByUserId(user.persistedId()));
  }

  private static String normalize(String value) {
    return value.strip().toLowerCase(Locale.ROOT);
  }

  public record LocalAuthentication(AuthenticatedUser user, String username) {}
}
