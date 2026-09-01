package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface JpaAccessRequestRepository extends Repository<AccessRequestEntity, UUID> {

  AccessRequestEntity save(AccessRequestEntity request);
}
