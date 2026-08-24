package com.interviewroadmap.catalog.model.entity;

import java.util.List;

public record TopicQuiz(
    String id, String title, String completionPolicy, List<TopicQuizQuestion> questions) {}
