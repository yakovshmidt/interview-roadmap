package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.TrackAvailability;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface TopicEntityRepository extends Repository<TopicEntity, UUID> {

  @Query(
      """
      select topic
      from TopicEntity topic
      join fetch topic.track track
      where track.id in :trackIds
        and topic.availability = :availability
      order by track.position, topic.position
      """)
  List<TopicEntity> findAllByTrackIdsAndAvailability(
      @Param("trackIds") Collection<UUID> trackIds,
      @Param("availability") TrackAvailability availability);
}
