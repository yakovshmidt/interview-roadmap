package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.TrackGrantEntity;
import com.interviewroadmap.identity.model.entity.TrackGrantId;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface TrackGrantRepository extends Repository<TrackGrantEntity, TrackGrantId> {

  Optional<TrackGrantEntity> findById(TrackGrantId id);

  TrackGrantEntity save(TrackGrantEntity grant);
}
