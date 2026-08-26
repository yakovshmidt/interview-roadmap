package com.interviewroadmap.catalog.model.response;

import java.util.List;
import org.jspecify.annotations.Nullable;

public record TopicContentPreviewResponse(
    TopicArticlePreviewResponse article,
    List<TopicProblemPreviewResponse> problems,
    @Nullable TopicQuizPreviewResponse quiz,
    @Nullable String outroMarkdown,
    List<TopicResourcePreviewResponse> resources) {}
