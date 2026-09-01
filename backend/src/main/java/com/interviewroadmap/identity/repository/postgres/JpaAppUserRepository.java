package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface JpaAppUserRepository extends Repository<AppUserEntity, UUID> {

  boolean existsByEmail(String email);

  AppUserEntity save(AppUserEntity user);
}
