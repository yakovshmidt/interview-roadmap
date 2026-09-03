package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.response.SessionResponse;
import com.interviewroadmap.identity.repository.AppUserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class AccountAccessService {

  private final AppUserRepository userRepository;

  public AccountAccessService(AppUserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Transactional(readOnly = true)
  public boolean isActive(UUID userId) {
    return userRepository.existsByIdAndStatus(userId, AppUserStatus.ACTIVE);
  }

  @Transactional(readOnly = true)
  public boolean isActiveAdministrator(UUID userId) {
    return userRepository.existsByIdAndStatusAndRole(userId, AppUserStatus.ACTIVE, UserRole.ADMIN);
  }

  @Transactional(readOnly = true)
  public Optional<SessionResponse> findSession(UUID userId) {
    return userRepository
        .findById(userId)
        .map(
            user ->
                SessionResponse.authenticated(
                    userId, user.status(), isActiveAdministrator(userId)));
  }
}
