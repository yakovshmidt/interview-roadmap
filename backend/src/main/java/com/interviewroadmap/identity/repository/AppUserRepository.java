package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppUserRepository extends Repository<AppUserEntity, UUID> {

  boolean existsByEmail(String email);

  boolean existsByIdAndStatus(UUID id, AppUserStatus status);

  AppUserEntity save(AppUserEntity user);
}
