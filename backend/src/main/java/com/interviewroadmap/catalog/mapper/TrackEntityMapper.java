package com.interviewroadmap.catalog.mapper;

import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class TrackEntityMapper {

  public Track toTrack(TrackEntity track, List<TopicEntity> topics) {
    Map<UUID, List<TopicEntity>> childrenByParent =
        topics.stream()
            .filter(topic -> topic.parentId() != null)
            .collect(Collectors.groupingBy(topic -> topic.parentId()));
    List<Topic> roots =
        topics.stream()
            .filter(topic -> topic.parentId() == null)
            .sorted(Comparator.comparingInt(TopicEntity::position))
            .map(topic -> toTopic(topic, childrenByParent))
            .toList();
    return new Track(track.key(), track.title(), roots);
  }

  private Topic toTopic(TopicEntity topic, Map<UUID, List<TopicEntity>> childrenByParent) {
    List<Topic> children =
        childrenByParent.getOrDefault(topic.id(), List.of()).stream()
            .sorted(Comparator.comparingInt(TopicEntity::position))
            .map(child -> toTopic(child, childrenByParent))
            .toList();
    return new Topic(
        topic.key(),
        topic.title(),
        topic.description(),
        topic.position(),
        topic.kind(),
        topic.availability(),
        children);
  }
}
