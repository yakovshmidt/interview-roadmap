package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.LearningTrackEntity;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

public interface LearningTrackRepository extends Repository<LearningTrackEntity, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<LearningTrackEntity> findByKeyAndAvailability(
      String key, TrackAvailability availability);
}
