package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AccessRequestRepository extends Repository<AccessRequestEntity, UUID> {

  AccessRequestEntity save(AccessRequestEntity request);
}
