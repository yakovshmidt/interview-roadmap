package com.interviewroadmap.catalog.api.model.response;

import java.util.List;

public record TrackResponse(String slug, String title, List<TopicResponse> topics) {}
