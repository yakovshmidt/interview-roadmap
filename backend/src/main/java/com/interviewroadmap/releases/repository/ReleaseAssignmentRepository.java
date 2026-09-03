package com.interviewroadmap.releases.repository;

import com.interviewroadmap.releases.model.entity.ReleaseAssignmentEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ReleaseAssignmentRepository extends Repository<ReleaseAssignmentEntity, UUID> {

  Optional<ReleaseAssignmentEntity> findByUserIdAndReleaseId(UUID userId, UUID releaseId);

  ReleaseAssignmentEntity save(ReleaseAssignmentEntity assignment);
}
