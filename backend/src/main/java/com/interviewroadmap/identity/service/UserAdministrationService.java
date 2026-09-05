package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.repository.AppUserRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class UserAdministrationService {

  private final AppUserRepository userRepository;

  public UserAdministrationService(AppUserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Transactional(readOnly = true)
  public List<UserSummary> list() {
    return userRepository.findAllByOrderByCreatedAtAscIdAsc().stream()
        .map(UserAdministrationService::toSummary)
        .toList();
  }

  private static UserSummary toSummary(AppUserEntity user) {
    return new UserSummary(
        user.persistedId(), user.email(), user.displayName(), user.status(), user.createdAt());
  }
}
