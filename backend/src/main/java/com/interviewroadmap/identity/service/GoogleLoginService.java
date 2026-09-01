package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.repository.GoogleAccountRepository;
import java.time.Instant;

public final class GoogleLoginService implements GoogleLogin {

  private final GoogleAccountRepository accountRepository;

  public GoogleLoginService(GoogleAccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  @Override
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    accountRepository.lock(identity);
    return accountRepository
        .findAndRecordLogin(identity, authenticatedAt)
        .orElseGet(
            () -> {
              if (accountRepository.emailExists(identity.email())) {
                throw new GoogleEmailAlreadyRegisteredException();
              }
              return accountRepository.createPending(identity, authenticatedAt);
            });
  }
}
