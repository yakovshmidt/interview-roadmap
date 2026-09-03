package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import com.interviewroadmap.identity.model.entity.AccessRequestSummary;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.repository.AccessRequestRepository;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public class AccessRequestAdministrationService {

  private final AccessRequestRepository accessRequestRepository;
  private final AppUserRepository userRepository;
  private final UserRoleRepository roleRepository;
  private final AdminAuditLogRepository adminAuditLogRepository;
  private final Clock clock;

  public AccessRequestAdministrationService(
      AccessRequestRepository accessRequestRepository,
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      AdminAuditLogRepository adminAuditLogRepository,
      Clock clock) {
    this.accessRequestRepository = accessRequestRepository;
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.adminAuditLogRepository = adminAuditLogRepository;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<AccessRequestSummary> list(AccessRequestStatus status) {
    return accessRequestRepository.findAllByStatus(status).stream()
        .map(AccessRequestAdministrationService::toSummary)
        .toList();
  }

  @Transactional
  public void approve(UUID requestId, UUID administratorId) {
    ResolutionContext context = lockResolutionContext(requestId, administratorId);
    if (context.request().status() == AccessRequestStatus.APPROVED) {
      return;
    }
    requirePending(context.request(), AccessRequestStatus.APPROVED);
    context.user().activate();
    context.request().approve(context.administrator(), Instant.now(clock));
    adminAuditLogRepository.save(
        AdminAuditLogEntity.accessRequestApproved(context.administrator(), context.user()));
  }

  @Transactional
  public void reject(UUID requestId, UUID administratorId) {
    ResolutionContext context = lockResolutionContext(requestId, administratorId);
    if (context.request().status() == AccessRequestStatus.REJECTED) {
      return;
    }
    requirePending(context.request(), AccessRequestStatus.REJECTED);
    context.user().reject();
    context.request().reject(context.administrator(), Instant.now(clock));
    adminAuditLogRepository.save(
        AdminAuditLogEntity.accessRequestRejected(context.administrator(), context.user()));
  }

  private ResolutionContext lockResolutionContext(UUID requestId, UUID administratorId) {
    AppUserEntity administrator =
        userRepository
            .findByIdForUpdate(administratorId)
            .filter(user -> user.status() == AppUserStatus.ACTIVE)
            .filter(
                user -> roleRepository.existsByUserIdAndRole(user.persistedId(), UserRole.ADMIN))
            .orElseThrow(AdministratorAccessDeniedException::new);
    UUID userId =
        accessRequestRepository
            .findUserIdById(requestId)
            .orElseThrow(() -> new AccessRequestNotFoundException(requestId));
    AppUserEntity user =
        userRepository
            .findByIdForUpdate(userId)
            .orElseThrow(() -> new IllegalStateException("Access request has no user"));
    AccessRequestEntity lockedRequest =
        accessRequestRepository
            .findByIdForUpdate(requestId)
            .orElseThrow(() -> new AccessRequestNotFoundException(requestId));
    return new ResolutionContext(administrator, user, lockedRequest);
  }

  private static void requirePending(
      AccessRequestEntity request, AccessRequestStatus requestedStatus) {
    if (request.status() != AccessRequestStatus.PENDING) {
      throw new AccessRequestDecisionConflictException(
          request.persistedId(), request.status(), requestedStatus);
    }
  }

  private static AccessRequestSummary toSummary(AccessRequestEntity request) {
    AppUserEntity user = request.user();
    return new AccessRequestSummary(
        request.persistedId(),
        user.persistedId(),
        user.email(),
        user.displayName(),
        request.status(),
        request.requestedAt());
  }

  private record ResolutionContext(
      AppUserEntity administrator, AppUserEntity user, AccessRequestEntity request) {}
}
