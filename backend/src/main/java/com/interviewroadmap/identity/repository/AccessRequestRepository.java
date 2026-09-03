package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AccessRequestEntity;
import com.interviewroadmap.identity.model.entity.AccessRequestStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AccessRequestRepository extends Repository<AccessRequestEntity, UUID> {

  AccessRequestEntity save(AccessRequestEntity request);

  Optional<AccessRequestEntity> findByUser_IdAndStatus(UUID userId, AccessRequestStatus status);

  @Query("select request.userId from AccessRequestEntity request where request.id = :id")
  Optional<UUID> findUserIdById(@Param("id") UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select request from AccessRequestEntity request where request.id = :id")
  Optional<AccessRequestEntity> findByIdForUpdate(@Param("id") UUID id);

  @Query(
      """
      select request from AccessRequestEntity request
      join fetch request.user
      where request.status = :status
      order by request.requestedAt, request.id
      """)
  List<AccessRequestEntity> findAllByStatus(@Param("status") AccessRequestStatus status);

  void delete(AccessRequestEntity request);
}
