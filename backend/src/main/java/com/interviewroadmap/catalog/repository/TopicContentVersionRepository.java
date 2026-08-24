package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import java.util.Optional;

public interface TopicContentVersionRepository {

  Optional<TopicContentVersion> findVersion(String trackSlug, String topicSlug, int versionNumber);
}
