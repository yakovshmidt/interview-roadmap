package com.interviewroadmap.catalog.repository.postgres;

import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.repository.TopicContentReferenceRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface JpaTopicContentReferenceRepository
    extends Repository<TopicEntity, UUID>, TopicContentReferenceRepository {

  @Override
  @Query(
      """
      select new com.interviewroadmap.catalog.model.entity.TopicContentReference(
        track.key,
        topic.key,
        topic.contentReference,
        topic.contentSha256
      )
      from TopicEntity topic
      join topic.track track
      where track.key = :trackKey
        and topic.key = :topicKey
        and topic.kind = com.interviewroadmap.catalog.model.entity.TopicKind.MATERIAL
        and topic.availability = com.interviewroadmap.catalog.model.entity.TrackAvailability.ACTIVE
      """)
  Optional<TopicContentReference> findByTrackKeyAndTopicKey(
      @Param("trackKey") String trackKey, @Param("topicKey") String topicKey);
}
