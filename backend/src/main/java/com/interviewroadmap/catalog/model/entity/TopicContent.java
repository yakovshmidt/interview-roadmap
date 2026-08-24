package com.interviewroadmap.catalog.model.entity;

import java.util.List;

public record TopicContent(
    TopicArticle article,
    List<TopicProblem> problems,
    TopicQuiz quiz,
    String outroMarkdown,
    List<TopicResource> resources) {}
