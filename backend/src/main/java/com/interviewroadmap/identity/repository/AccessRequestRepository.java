package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AccessRequestRepository extends Repository<AccessRequestEntity, UUID> {

  AccessRequestEntity save(AccessRequestEntity request);

  Optional<AccessRequestEntity> findByUser_IdAndStatus(UUID userId, AccessRequestStatus status);

  void delete(AccessRequestEntity request);
}
