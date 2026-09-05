package com.interviewroadmap.progress.repository;

import com.interviewroadmap.progress.model.entity.TopicCheckpointCompletionEntity;
import com.interviewroadmap.progress.model.entity.TopicCheckpointCompletionId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TopicCheckpointCompletionRepository
    extends Repository<TopicCheckpointCompletionEntity, TopicCheckpointCompletionId> {

  boolean existsById(TopicCheckpointCompletionId id);

  List<TopicCheckpointCompletionEntity> findAllByUserIdAndTopicId(UUID userId, UUID topicId);

  TopicCheckpointCompletionEntity save(TopicCheckpointCompletionEntity completion);

  void deleteById(TopicCheckpointCompletionId id);
}
