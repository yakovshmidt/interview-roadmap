package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserPage;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
  public UserPage search(
      String search,
      @Nullable Boolean administrator,
      @Nullable AppUserStatus status,
      int page,
      int size,
      String sort,
      Sort.Direction direction) {
    String sortProperty =
        switch (sort) {
          case "name" -> "displayName";
          case "email" -> "email";
          case "createdAt" -> "createdAt";
          default -> throw new IllegalArgumentException("Unsupported user sort");
        };
    Page<AppUserEntity> result =
        userRepository.searchForAdministration(
            escapeSearch(search.strip().toLowerCase(Locale.ROOT)),
            administrator,
            status,
            UserRole.ADMIN,
            PageRequest.of(page, size, Sort.by(direction, sortProperty).and(Sort.by("id"))));
    return new UserPage(
        result.getContent().stream().map(this::toSummary).toList(),
        result.getNumber(),
        result.getSize(),
        result.getTotalElements(),
        result.getTotalPages());
  }

  private UserSummary toSummary(AppUserEntity user) {
    return toSummary(
        user, roleRepository.existsByUserIdAndRole(user.persistedId(), UserRole.ADMIN));
  }

  private static String escapeSearch(String search) {
    return search.replace("!", "!!").replace("%", "!%").replace("_", "!_");
  }

  private UserSummary toSummary(AppUserEntity user, boolean administrator) {
    return new UserSummary(
        user.persistedId(),
        user.email(),
        user.emailVerified(),
        user.displayName(),
        user.status(),
        user.createdAt(),
        administrator);
  }
}
