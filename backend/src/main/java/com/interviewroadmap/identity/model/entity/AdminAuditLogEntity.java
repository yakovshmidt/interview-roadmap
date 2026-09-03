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

@Entity
@Table(name = "admin_audit_log")
public class AdminAuditLogEntity {

  @Id @GeneratedValue private UUID id;

  @ManyToOne
  @JoinColumn(name = "admin_user_id", nullable = false)
  private AppUserEntity administrator;

  @Column(nullable = false)
  private String action;

  @ManyToOne
  @JoinColumn(name = "target_user_id", nullable = false)
  private AppUserEntity targetUser;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected AdminAuditLogEntity() {}

  public static AdminAuditLogEntity administratorCreated(AppUserEntity administrator) {
    return create("BOOTSTRAP_ADMIN_CREATED", administrator);
  }

  public static AdminAuditLogEntity administratorPromoted(AppUserEntity administrator) {
    return create("BOOTSTRAP_ADMIN_PROMOTED", administrator);
  }

  private static AdminAuditLogEntity create(String action, AppUserEntity administrator) {
    AdminAuditLogEntity auditLog = new AdminAuditLogEntity();
    auditLog.administrator = administrator;
    auditLog.action = action;
    auditLog.targetUser = administrator;
    return auditLog;
  }
}
