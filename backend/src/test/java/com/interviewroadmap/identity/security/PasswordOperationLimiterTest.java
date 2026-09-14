package com.interviewroadmap.identity.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PasswordOperationLimiterTest {

  @Test
  void rejectsWorkWhenTheConcurrencyBudgetIsExhausted() {
    PasswordOperationLimiter limiter = new PasswordOperationLimiter(0);

    assertThatThrownBy(() -> limiter.execute(() -> true))
        .isInstanceOf(AuthenticationCapacityException.class);
  }
}
