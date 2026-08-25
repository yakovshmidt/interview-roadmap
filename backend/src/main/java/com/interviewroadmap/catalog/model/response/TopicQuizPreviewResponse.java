package com.interviewroadmap.catalog.model.response;

import java.util.List;

public record TopicQuizPreviewResponse(
    String id,
    String title,
    String completionPolicy,
    List<TopicQuizQuestionPreviewResponse> questions) {}
