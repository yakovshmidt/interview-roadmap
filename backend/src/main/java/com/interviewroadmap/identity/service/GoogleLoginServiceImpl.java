package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import com.interviewroadmap.identity.repository.GoogleAccountRepository;
import java.time.Instant;

public final class GoogleLoginServiceImpl implements GoogleLoginService {

  private final GoogleAccountRepository accountRepository;

  public GoogleLoginServiceImpl(GoogleAccountRepository accountRepository) {
    this.accountRepository = accountRepository;
  }

  @Override
  public AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt) {
    accountRepository.lockIdentityAndEmail(identity);
    return accountRepository
        .findAndRecordLogin(identity, authenticatedAt)
        .orElseGet(
            () -> {
              if (accountRepository.existsByEmail(identity.email())) {
                throw new GoogleEmailAlreadyRegisteredException();
              }
              return accountRepository.createPending(identity, authenticatedAt);
            });
  }
}
