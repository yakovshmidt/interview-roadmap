package com.interviewroadmap.identity.repository;

import com.interviewroadmap.catalog.repository.CurriculumAccessRepository;
import com.interviewroadmap.identity.model.entity.AppUserEntity;
import com.interviewroadmap.identity.model.entity.AppUserStatus;
import com.interviewroadmap.identity.model.entity.UserRole;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

  @Query(
      """
      select user
      from AppUserEntity user
      where (:search = ''
          or lower(user.displayName) like concat('%', :search, '%') escape '!'
          or lower(user.email) like concat('%', :search, '%') escape '!')
        and (:status is null or user.status = :status)
        and (:administrator is null
          or (:administrator = true and exists (
              select role.userId from UserRoleEntity role
              where role.userId = user.id and role.role = :adminRole))
          or (:administrator = false and not exists (
              select role.userId from UserRoleEntity role
              where role.userId = user.id and role.role = :adminRole)))
      """)
  Page<AppUserEntity> searchForAdministration(
      @Param("search") String search,
      @Param("administrator") @Nullable Boolean administrator,
      @Param("status") @Nullable AppUserStatus status,
      @Param("adminRole") UserRole adminRole,
      Pageable pageable);

  AppUserEntity save(AppUserEntity user);
}
