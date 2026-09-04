package com.interviewroadmap.catalog.mapper;

import com.interviewroadmap.catalog.model.entity.Topic;
import com.interviewroadmap.catalog.model.entity.TopicEntity;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.model.entity.TrackEntity;
import java.util.List;

public class TrackEntityMapper {

  public Track toTrack(TrackEntity track, List<TopicEntity> topics) {
    return new Track(track.key(), track.title(), topics.stream().map(this::toTopic).toList());
  }

  private Topic toTopic(TopicEntity topic) {
    return new Topic(topic.key(), topic.title(), topic.description(), topic.position());
  }
}
