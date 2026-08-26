package com.interviewroadmap.catalog.model.entity;

import java.util.List;
import org.jspecify.annotations.Nullable;

public record TopicContent(
    TopicArticle article,
    List<TopicProblem> problems,
    @Nullable TopicQuiz quiz,
    @Nullable String outroMarkdown,
    List<TopicResource> resources) {}
