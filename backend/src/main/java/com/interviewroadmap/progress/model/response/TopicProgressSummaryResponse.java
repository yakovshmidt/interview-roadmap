package com.interviewroadmap.progress.model.response;

import com.interviewroadmap.progress.model.TopicProgressState;

public record TopicProgressSummaryResponse(String topicKey, TopicProgressState state) {}
