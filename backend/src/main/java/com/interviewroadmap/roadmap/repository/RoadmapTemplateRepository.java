package com.interviewroadmap.roadmap.repository;

import com.interviewroadmap.roadmap.model.entity.RoadmapTemplateEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RoadmapTemplateRepository extends Repository<RoadmapTemplateEntity, UUID> {

  List<RoadmapTemplateEntity> findAllByOrderByNameAsc();

  Optional<RoadmapTemplateEntity> findById(UUID id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select template from RoadmapTemplateEntity template where template.id = :id")
  Optional<RoadmapTemplateEntity> findByIdForUpdate(@Param("id") UUID id);

  boolean existsByName(String name);

  RoadmapTemplateEntity saveAndFlush(RoadmapTemplateEntity template);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      "delete from RoadmapTemplateEntity template where template.id = :id and template.version = :expectedVersion")
  int deleteByIdAndVersion(@Param("id") UUID id, @Param("expectedVersion") long expectedVersion);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      """
      update RoadmapTemplateEntity template
      set template.name = :name,
          template.description = :description,
          template.version = template.version + 1,
          template.updatedAt = CURRENT_TIMESTAMP
      where template.id = :id and template.version = :expectedVersion
      """)
  int updateMetadata(
      @Param("id") UUID id,
      @Param("expectedVersion") long expectedVersion,
      @Param("name") String name,
      @Param("description") String description);
}
