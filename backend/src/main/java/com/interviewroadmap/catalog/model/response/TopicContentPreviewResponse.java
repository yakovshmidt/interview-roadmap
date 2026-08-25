package com.interviewroadmap.catalog.model.response;

import java.util.List;

public record TopicContentPreviewResponse(
    TopicArticlePreviewResponse article,
    List<TopicProblemPreviewResponse> problems,
    TopicQuizPreviewResponse quiz,
    String outroMarkdown,
    List<TopicResourcePreviewResponse> resources) {}
