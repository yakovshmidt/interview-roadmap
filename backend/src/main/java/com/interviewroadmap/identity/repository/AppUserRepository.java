package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AppUserRepository extends Repository<AppUserEntity, UUID> {

  boolean existsByEmail(String email);

  AppUserEntity save(AppUserEntity user);
}
