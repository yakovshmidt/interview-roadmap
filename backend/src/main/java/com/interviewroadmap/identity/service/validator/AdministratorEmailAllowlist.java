package com.interviewroadmap.identity.service.validator;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class AdministratorEmailAllowlist {

  private final Set<String> emails;

  public AdministratorEmailAllowlist(String configuredEmails) {
    this.emails =
        Arrays.stream(configuredEmails.split(","))
            .map(String::strip)
            .filter(email -> !email.isEmpty())
            .map(email -> email.toLowerCase(Locale.ROOT))
            .collect(Collectors.toUnmodifiableSet());
  }

  public boolean contains(String email) {
    return emails.contains(email.toLowerCase(Locale.ROOT));
  }
}
