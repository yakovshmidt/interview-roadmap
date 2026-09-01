package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.service.GoogleLogin;
import java.time.Instant;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGoogleLogin implements GoogleLogin {

  private final GoogleLogin delegate;

  public TransactionalGoogleLogin(GoogleLogin delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    return delegate.authenticate(identity, authenticatedAt);
  }
}
