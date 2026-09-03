package com.interviewroadmap.releases.repository;

import com.interviewroadmap.releases.model.entity.ContentReleaseEntity;
import com.interviewroadmap.releases.model.entity.ContentReleaseStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ContentReleaseRepository extends Repository<ContentReleaseEntity, UUID> {

  Optional<ContentReleaseEntity> findByIdAndStatus(UUID id, ContentReleaseStatus status);
}
