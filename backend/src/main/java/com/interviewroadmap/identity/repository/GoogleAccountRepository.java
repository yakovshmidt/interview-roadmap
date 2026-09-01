package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import java.time.Instant;
import java.util.Optional;

public interface GoogleAccountRepository {

  void lock(GoogleIdentity identity);

  Optional<AuthenticatedUser> findAndRecordLogin(GoogleIdentity identity, Instant authenticatedAt);

  boolean emailExists(String email);

  AuthenticatedUser createPending(GoogleIdentity identity, Instant authenticatedAt);
}
