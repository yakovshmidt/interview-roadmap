package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.entity.UserSummary;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class UserAdministrationService {

  private final AppUserRepository userRepository;
  private final UserRoleRepository roleRepository;
  private final AdminAuditLogRepository adminAuditLogRepository;

  public UserAdministrationService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.adminAuditLogRepository = adminAuditLogRepository;
  }

  @Transactional(readOnly = true)
  public List<UserSummary> list(AppUserStatus status) {
    return userRepository.findAllByStatusOrderByCreatedAtAscIdAsc(status).stream()
        .map(UserAdministrationService::toSummary)
        .toList();
  }

  @Transactional
  public void approve(UUID userId, UUID administratorId) {
    UserDecisionContext context = lockDecisionContext(userId, administratorId);
    if (context.user().status() == AppUserStatus.ACTIVE) {
      return;
    }
    requirePending(context.user(), AppUserStatus.ACTIVE);
    context.user().activate();
    adminAuditLogRepository.save(
        AdminAuditLogEntity.userApproved(context.administrator(), context.user()));
  }

  @Transactional
  public void reject(UUID userId, UUID administratorId) {
    UserDecisionContext context = lockDecisionContext(userId, administratorId);
    if (context.user().status() == AppUserStatus.REJECTED) {
      return;
    }
    requirePending(context.user(), AppUserStatus.REJECTED);
    context.user().reject();
    adminAuditLogRepository.save(
        AdminAuditLogEntity.userRejected(context.administrator(), context.user()));
  }

  private UserDecisionContext lockDecisionContext(UUID userId, UUID administratorId) {
    AppUserEntity administrator =
        userRepository
            .findByIdForUpdate(administratorId)
            .filter(user -> user.status() == AppUserStatus.ACTIVE)
            .filter(
                user -> roleRepository.existsByUserIdAndRole(user.persistedId(), UserRole.ADMIN))
            .orElseThrow(AdministratorAccessDeniedException::new);
    AppUserEntity user =
        userRepository
            .findByIdForUpdate(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));
    return new UserDecisionContext(administrator, user);
  }

  private static void requirePending(AppUserEntity user, AppUserStatus requestedStatus) {
    if (user.status() != AppUserStatus.PENDING) {
      throw new UserStatusConflictException(user.persistedId(), user.status(), requestedStatus);
    }
  }

  private static UserSummary toSummary(AppUserEntity user) {
    return new UserSummary(
        user.persistedId(), user.email(), user.displayName(), user.status(), user.createdAt());
  }

  private record UserDecisionContext(AppUserEntity administrator, AppUserEntity user) {}
}
