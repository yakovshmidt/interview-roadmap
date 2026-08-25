package com.interviewroadmap.catalog.model.response;

import java.util.List;

public record TrackResponse(String key, String title, List<TopicResponse> topics) {}
