package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.repository.AppUserRepository;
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
}
