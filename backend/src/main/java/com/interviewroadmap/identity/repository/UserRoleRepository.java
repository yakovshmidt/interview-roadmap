package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.UserRoleEntity;
import com.interviewroadmap.identity.model.entity.UserRoleId;
import org.springframework.data.repository.Repository;

public interface UserRoleRepository extends Repository<UserRoleEntity, UserRoleId> {

  UserRoleEntity save(UserRoleEntity role);
}
