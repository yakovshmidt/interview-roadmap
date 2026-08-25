package com.interviewroadmap.catalog.model.entity;

import java.util.List;

public record Track(String key, String title, List<Topic> topics) {}
