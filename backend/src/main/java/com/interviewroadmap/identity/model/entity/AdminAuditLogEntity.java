package com.interviewroadmap.identity.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "admin_audit_log")
public class AdminAuditLogEntity {

  @Id @GeneratedValue private UUID id;

  @Nullable
  @ManyToOne
  @JoinColumn(name = "actor_user_id")
  private AppUserEntity actor;

  @ManyToOne
  @JoinColumn(name = "target_user_id", nullable = false)
  private AppUserEntity targetUser;

  @Column(nullable = false)
  private String action;

  @Nullable
  @Column(name = "track_id")
  private UUID trackId;

  @Nullable
  @Column(name = "roadmap_template_id")
  private UUID roadmapTemplateId;

  @Nullable
  @Column(name = "roadmap_template_version")
  private Long roadmapTemplateVersion;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected AdminAuditLogEntity() {}

  public static AdminAuditLogEntity administratorCreated(AppUserEntity administrator) {
    return bootstrap("BOOTSTRAP_ADMIN_CREATED", administrator);
  }

  public static AdminAuditLogEntity administratorPromoted(AppUserEntity administrator) {
    return bootstrap("BOOTSTRAP_ADMIN_PROMOTED", administrator);
  }

  public static AdminAuditLogEntity trackGranted(
      AppUserEntity administrator, AppUserEntity user, UUID trackId) {
    AdminAuditLogEntity auditLog = administratorAction("TRACK_GRANTED", administrator, user);
    auditLog.trackId = trackId;
    return auditLog;
  }

  public static AdminAuditLogEntity trackRevoked(
      AppUserEntity administrator, AppUserEntity user, UUID trackId) {
    AdminAuditLogEntity auditLog = administratorAction("TRACK_REVOKED", administrator, user);
    auditLog.trackId = trackId;
    return auditLog;
  }

  public static AdminAuditLogEntity roadmapUpdated(
      AppUserEntity administrator, AppUserEntity user) {
    return administratorAction("ROADMAP_UPDATED", administrator, user);
  }

  public static AdminAuditLogEntity roadmapTemplateCreated(
      AppUserEntity administrator, UUID templateId, long templateVersion) {
    return templateAction(
        "ROADMAP_TEMPLATE_CREATED", administrator, administrator, templateId, templateVersion);
  }

  public static AdminAuditLogEntity roadmapTemplateUpdated(
      AppUserEntity administrator, UUID templateId, long templateVersion) {
    return templateAction(
        "ROADMAP_TEMPLATE_UPDATED", administrator, administrator, templateId, templateVersion);
  }

  public static AdminAuditLogEntity roadmapTemplateDeleted(
      AppUserEntity administrator, UUID templateId, long templateVersion) {
    return templateAction(
        "ROADMAP_TEMPLATE_DELETED", administrator, administrator, templateId, templateVersion);
  }

  public static AdminAuditLogEntity roadmapTemplateApplied(
      AppUserEntity administrator, AppUserEntity user, UUID templateId, long templateVersion) {
    return templateAction(
        "ROADMAP_TEMPLATE_APPLIED", administrator, user, templateId, templateVersion);
  }

  private static AdminAuditLogEntity templateAction(
      String action,
      AppUserEntity administrator,
      AppUserEntity target,
      UUID templateId,
      long templateVersion) {
    AdminAuditLogEntity auditLog = administratorAction(action, administrator, target);
    auditLog.roadmapTemplateId = templateId;
    auditLog.roadmapTemplateVersion = templateVersion;
    return auditLog;
  }

  private static AdminAuditLogEntity bootstrap(String action, AppUserEntity administrator) {
    AdminAuditLogEntity auditLog = new AdminAuditLogEntity();
    auditLog.action = action;
    auditLog.targetUser = administrator;
    return auditLog;
  }

  private static AdminAuditLogEntity administratorAction(
      String action, AppUserEntity administrator, AppUserEntity user) {
    AdminAuditLogEntity auditLog = new AdminAuditLogEntity();
    auditLog.actor = administrator;
    auditLog.action = action;
    auditLog.targetUser = user;
    return auditLog;
  }
}
