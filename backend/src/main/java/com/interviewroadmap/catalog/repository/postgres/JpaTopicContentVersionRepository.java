package com.interviewroadmap.catalog.repository.postgres;

import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.model.entity.TopicContentVersionEntity;
import com.interviewroadmap.catalog.repository.TopicContentVersionRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface JpaTopicContentVersionRepository
    extends Repository<TopicContentVersionEntity, UUID>, TopicContentVersionRepository {

  @Override
  @Query(
      """
      select new com.interviewroadmap.catalog.model.entity.TopicContentVersion(
        track.key,
        topic.key,
        version.versionNumber,
        version.contentReference,
        version.contentSha256
      )
      from TopicContentVersionEntity version
      join version.topic topic
      join topic.track track
      where track.key = :trackKey
        and topic.key = :topicKey
        and version.versionNumber = :versionNumber
      """)
  Optional<TopicContentVersion> findVersion(
      @Param("trackKey") String trackKey,
      @Param("topicKey") String topicKey,
      @Param("versionNumber") int versionNumber);
}
