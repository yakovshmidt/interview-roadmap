package com.interviewroadmap.identity.model.entity;

import java.util.UUID;

public record AuthenticatedUser(UUID id, AppUserStatus status) {}
