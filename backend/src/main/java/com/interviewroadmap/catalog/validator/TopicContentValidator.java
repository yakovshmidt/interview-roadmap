package com.interviewroadmap.catalog.validator;

import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import java.util.regex.Pattern;

public final class TopicContentValidator {

  private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  public void validate(TopicContentVersion version) {
    if (version == null) {
      throw new IllegalArgumentException("Topic content version is required");
    }
    if (!isSlug(version.trackSlug()) || !isSlug(version.topicSlug())) {
      throw new IllegalArgumentException("Topic content slugs are invalid");
    }
    if (version.version() <= 0) {
      throw new IllegalArgumentException("Topic content version must be positive");
    }
    if (version.contentReference() == null || version.contentReference().isBlank()) {
      throw new IllegalArgumentException("Topic content reference is required");
    }
    if (version.contentSha256() == null || !SHA_256.matcher(version.contentSha256()).matches()) {
      throw new IllegalArgumentException("Topic content checksum is invalid");
    }
  }

  private boolean isSlug(String value) {
    return value != null && SLUG.matcher(value).matches();
  }
}
