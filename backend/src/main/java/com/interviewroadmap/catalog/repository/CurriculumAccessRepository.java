package com.interviewroadmap.catalog.repository;

import java.util.UUID;

public interface CurriculumAccessRepository {

  boolean hasAdministratorAccess(UUID userId);
}
