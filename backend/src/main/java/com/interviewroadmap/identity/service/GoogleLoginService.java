package com.interviewroadmap.identity.service;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;
import com.interviewroadmap.identity.model.entity.GoogleIdentity;
import java.time.Instant;

public interface GoogleLoginService {

  AuthenticatedUser authenticate(GoogleIdentity identity, Instant authenticatedAt);
}
