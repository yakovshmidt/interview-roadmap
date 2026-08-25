package com.interviewroadmap.catalog.validator;

import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import java.util.regex.Pattern;

public final class TopicContentValidator {

  private static final Pattern KEY = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  public void validateLookup(String trackKey, String topicKey, int versionNumber) {
    if (!isKey(trackKey) || !isKey(topicKey)) {
      throw new InvalidTopicContentLookupException("Topic content keys are invalid");
    }
    if (versionNumber <= 0) {
      throw new InvalidTopicContentLookupException("Topic content version must be positive");
    }
  }

  public void validate(TopicContentVersion version) {
    if (version == null) {
      throw new IllegalArgumentException("Topic content version is required");
    }
    validateLookup(version.trackKey(), version.topicKey(), version.version());
    if (version.contentReference() == null || version.contentReference().isBlank()) {
      throw new IllegalArgumentException("Topic content reference is required");
    }
    if (version.contentSha256() == null || !SHA_256.matcher(version.contentSha256()).matches()) {
      throw new IllegalArgumentException("Topic content checksum is invalid");
    }
  }

  private boolean isKey(String value) {
    return value != null && KEY.matcher(value).matches();
  }
}
