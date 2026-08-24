package com.interviewroadmap.catalog.application;

import java.util.List;

public record PublicTrack(String slug, String title, List<PublicTopic> topics) {}
