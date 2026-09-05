package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.TopicKind;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TopicEntityRepository extends Repository<TopicEntity, UUID> {

  List<TopicEntity> findAllByTrack_IdInAndAvailabilityOrderByTrack_PositionAscPositionAsc(
      Collection<UUID> trackIds, TrackAvailability availability);

  Optional<TopicEntity> findByTrack_IdAndKeyAndAvailabilityAndKind(
      UUID trackId, String key, TrackAvailability availability, TopicKind kind);
}
