package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AdminAuditLogEntity;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAuditLogRepository extends Repository<AdminAuditLogEntity, UUID> {

  AdminAuditLogEntity save(AdminAuditLogEntity auditLog);
}
