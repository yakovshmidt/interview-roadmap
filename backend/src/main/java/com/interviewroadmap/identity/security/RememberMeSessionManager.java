package com.interviewroadmap.identity.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import org.springframework.session.security.web.authentication.SpringSessionRememberMeServices;

/** Applies an explicit persistent-session choice only after authentication succeeds. */
public final class RememberMeSessionManager {

  static final String REMEMBER_ME_PARAMETER = "remember-me";
  static final String REMEMBER_ME_SESSION_ATTRIBUTE =
      RememberMeSessionManager.class.getName() + ".enabled";

  private final int rememberedSessionSeconds;

  public RememberMeSessionManager(Duration rememberedSessionDuration) {
    if (rememberedSessionDuration.isNegative() || rememberedSessionDuration.isZero()) {
      throw new IllegalArgumentException("rememberedSessionDuration must be positive");
    }
    this.rememberedSessionSeconds = Math.toIntExact(rememberedSessionDuration.toSeconds());
  }

  public void capturePreference(HttpServletRequest request) {
    HttpSession session = request.getSession();
    if (Boolean.parseBoolean(request.getParameter(REMEMBER_ME_PARAMETER))) {
      session.setAttribute(REMEMBER_ME_SESSION_ATTRIBUTE, Boolean.TRUE);
    } else {
      session.removeAttribute(REMEMBER_ME_SESSION_ATTRIBUTE);
    }
  }

  public void applyAfterAuthentication(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session == null
        || !Boolean.TRUE.equals(session.getAttribute(REMEMBER_ME_SESSION_ATTRIBUTE))) {
      return;
    }
    session.removeAttribute(REMEMBER_ME_SESSION_ATTRIBUTE);
    session.setMaxInactiveInterval(rememberedSessionSeconds);
    request.setAttribute(SpringSessionRememberMeServices.REMEMBER_ME_LOGIN_ATTR, Boolean.TRUE);
  }

  public void clearPreference(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
      session.removeAttribute(REMEMBER_ME_SESSION_ATTRIBUTE);
    }
  }
}
