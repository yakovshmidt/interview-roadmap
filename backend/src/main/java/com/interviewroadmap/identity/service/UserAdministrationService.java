package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class UserAdministrationService {

  private final AppUserRepository userRepository;
  private final UserRoleRepository roleRepository;

  public UserAdministrationService(
      AppUserRepository userRepository, UserRoleRepository roleRepository) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
  }

  @Transactional(readOnly = true)
  public List<UserSummary> listExcluding(UUID excludedUserId) {
    return userRepository.findAllByIdNotOrderByCreatedAtAscIdAsc(excludedUserId).stream()
        .map(this::toSummary)
        .toList();
  }

  private UserSummary toSummary(AppUserEntity user) {
    return new UserSummary(
        user.persistedId(),
        user.email(),
        user.emailVerified(),
        user.displayName(),
        user.status(),
        user.createdAt(),
        roleRepository.existsByUserIdAndRole(user.persistedId(), UserRole.ADMIN));
  }
}
