package com.interviewroadmap.catalog.application;

import java.util.List;

public record Track(String slug, String title, List<Topic> topics) {}
