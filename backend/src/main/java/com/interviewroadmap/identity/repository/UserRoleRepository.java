package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.UserRole;
import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.model.entity.UserRoleId;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UserRoleRepository extends Repository<UserRoleEntity, UserRoleId> {

  UserRoleEntity save(UserRoleEntity role);

  boolean existsByUserIdAndRole(UUID userId, UserRole role);
}
