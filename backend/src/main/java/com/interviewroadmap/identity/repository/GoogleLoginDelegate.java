package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.service.GoogleLoginService;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;

public class GoogleLoginDelegate implements GoogleLoginService {

  private final GoogleLoginService delegate;

  public GoogleLoginDelegate(GoogleLoginService delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    return delegate.authenticate(identity, authenticatedAt);
  }
}
