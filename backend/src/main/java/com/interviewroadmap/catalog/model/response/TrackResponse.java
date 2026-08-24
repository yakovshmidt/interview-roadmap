package com.interviewroadmap.catalog.model.response;

import java.util.List;

public record TrackResponse(String slug, String title, List<TopicResponse> topics) {}
