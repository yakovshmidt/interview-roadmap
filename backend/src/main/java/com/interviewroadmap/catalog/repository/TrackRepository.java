package com.interviewroadmap.catalog.repository;

import com.interviewroadmap.catalog.model.entity.Track;
import java.util.List;

public interface TrackRepository {

  List<Track> listTracks();
}
