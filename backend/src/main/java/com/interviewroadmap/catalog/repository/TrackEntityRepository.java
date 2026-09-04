package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TrackEntityRepository extends Repository<TrackEntity, UUID> {

  Optional<TrackEntity> findByKeyAndAvailability(String key, TrackAvailability availability);

  List<TrackEntity> findAllByIdInAndAvailabilityOrderByPositionAsc(
      Collection<UUID> ids, TrackAvailability availability);

  List<TrackEntity> findAllByAvailabilityOrderByPositionAsc(TrackAvailability availability);
}
