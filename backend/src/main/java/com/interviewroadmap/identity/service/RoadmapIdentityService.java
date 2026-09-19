package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.RoadmapUserAccess;
import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.repository.AdminAuditLogRepository;
import com.interviewroadmap.identity.repository.AppUserRepository;
import com.interviewroadmap.identity.repository.TrackGrantRepository;
import com.interviewroadmap.identity.repository.UserRoleRepository;
import java.util.HashSet;
import java.util.UUID;

public class RoadmapIdentityService {

  private final AppUserRepository userRepository;
  private final UserRoleRepository roleRepository;
  private final TrackGrantRepository grantRepository;
  private final AdminAuditLogRepository auditLogRepository;

  public RoadmapIdentityService(
      AppUserRepository userRepository,
      UserRoleRepository roleRepository,
      TrackGrantRepository grantRepository,
      AdminAuditLogRepository auditLogRepository) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.grantRepository = grantRepository;
    this.auditLogRepository = auditLogRepository;
  }

  public RoadmapUserAccess requireActiveUserAccess(UUID userId) {
    requireActiveUser(userId);
    return new RoadmapUserAccess(
        roleRepository.existsByUserIdAndRole(userId, UserRole.ADMIN),
        new HashSet<>(grantRepository.findAccessibleTrackIds(userId)),
        new HashSet<>(grantRepository.findPersonalRoadmapExcludedTrackIds(userId)));
  }

  public void requireActiveAdministrator(UUID administratorId) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    if (!roleRepository.existsByUserIdAndRole(administratorId, UserRole.ADMIN)) {
      throw new AdministratorAccessDeniedException();
    }
  }

  public void requireRoadmapManagementAccess(UUID userId, UUID administratorId) {
    requireActiveAdministrator(administratorId);
    RoadmapUserAccess target = requireActiveUserAccess(userId);
    if (target.administrator() && !userId.equals(administratorId)) {
      throw new AdministratorAccessDeniedException();
    }
  }

  public void recordRoadmapUpdated(UUID administratorId, UUID userId) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    AppUserEntity user = requireActiveUser(userId);
    auditLogRepository.save(AdminAuditLogEntity.roadmapUpdated(administrator, user));
  }

  public void recordRoadmapTemplateCreated(
      UUID administratorId, UUID templateId, long templateVersion) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    auditLogRepository.save(
        AdminAuditLogEntity.roadmapTemplateCreated(administrator, templateId, templateVersion));
  }

  public void recordRoadmapTemplateUpdated(
      UUID administratorId, UUID templateId, long templateVersion) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    auditLogRepository.save(
        AdminAuditLogEntity.roadmapTemplateUpdated(administrator, templateId, templateVersion));
  }

  public void recordRoadmapTemplateDeleted(
      UUID administratorId, UUID templateId, long templateVersion) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    auditLogRepository.save(
        AdminAuditLogEntity.roadmapTemplateDeleted(administrator, templateId, templateVersion));
  }

  public void recordRoadmapTemplateApplied(
      UUID administratorId, UUID userId, UUID templateId, long templateVersion) {
    AppUserEntity administrator = requireActiveUser(administratorId);
    AppUserEntity user = requireActiveUser(userId);
    auditLogRepository.save(
        AdminAuditLogEntity.roadmapTemplateApplied(
            administrator, user, templateId, templateVersion));
  }

  private AppUserEntity requireActiveUser(UUID userId) {
    AppUserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    if (user.status() != AppUserStatus.ACTIVE) {
      throw new UserTrackGrantConflictException(userId, user.status());
    }
    return user;
  }
}
