package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import java.util.Optional;

public interface TopicContentReferenceRepository {

  Optional<TopicContentReference> findByTrackKeyAndTopicKey(String trackKey, String topicKey);
}
