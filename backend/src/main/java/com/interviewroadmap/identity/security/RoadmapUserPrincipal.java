package com.interviewroadmap.identity.security;

import com.interviewroadmap.identity.model.entity.AuthenticatedUser;

/** Common application identity shared by local credentials and external providers. */
public interface RoadmapUserPrincipal {

  AuthenticatedUser authenticatedUser();
}
