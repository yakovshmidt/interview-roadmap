package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends Repository<AppUserEntity, UUID> {

  boolean existsByEmail(String email);

  boolean existsByIdAndStatus(UUID id, AppUserStatus status);

  @Query(
      """
      select (count(user) > 0)
      from AppUserEntity user, UserRoleEntity role
      where user.id = :id
        and user.status = :status
        and role.userId = user.id
        and role.role = :role
      """)
  boolean existsByIdAndStatusAndRole(
      @Param("id") UUID id, @Param("status") AppUserStatus status, @Param("role") UserRole role);

  Optional<AppUserEntity> findById(UUID id);

  List<AppUserEntity> findAllByStatusOrderByCreatedAtAscIdAsc(AppUserStatus status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select user from AppUserEntity user where user.id = :id")
  Optional<AppUserEntity> findByIdForUpdate(@Param("id") UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select user from AppUserEntity user where user.id in :ids order by user.id")
  List<AppUserEntity> findAllByIdForUpdate(@Param("ids") List<UUID> ids);

  AppUserEntity save(AppUserEntity user);
}
