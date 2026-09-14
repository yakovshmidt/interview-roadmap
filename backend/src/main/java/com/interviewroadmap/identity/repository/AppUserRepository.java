package com.interviewroadmap.identity.repository;

import com.interviewroadmap.catalog.repository.CurriculumAccessRepository;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository
    extends Repository<AppUserEntity, UUID>, CurriculumAccessRepository {

  boolean existsByEmailAndEmailVerified(String email, boolean emailVerified);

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

  @Override
  default boolean hasAdministratorAccess(UUID userId) {
    return existsByIdAndStatusAndRole(userId, AppUserStatus.ACTIVE, UserRole.ADMIN);
  }

  Optional<AppUserEntity> findById(UUID id);

  Optional<AppUserEntity> findByEmailAndEmailVerified(String email, boolean emailVerified);

  @Modifying
  @Query(
      """
      update AppUserEntity user
      set user.lastLoginAt = :authenticatedAt
      where user.id = :id
        and (user.lastLoginAt is null or user.lastLoginAt <= :authenticatedAt)
      """)
  int recordLogin(@Param("id") UUID id, @Param("authenticatedAt") Instant authenticatedAt);

  List<AppUserEntity> findAllByIdNotOrderByCreatedAtAscIdAsc(UUID excludedUserId);

  AppUserEntity save(AppUserEntity user);
}
