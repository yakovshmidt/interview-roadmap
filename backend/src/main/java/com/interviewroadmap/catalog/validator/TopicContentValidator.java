package com.interviewroadmap.catalog.validator;

import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import java.util.regex.Pattern;

public final class TopicContentValidator {

  private static final Pattern KEY = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  public void validateLookup(String trackKey, String topicKey) {
    if (!isKey(trackKey) || !isKey(topicKey)) {
      throw new InvalidTopicContentLookupException("Topic content keys are invalid");
    }
  }

  public void validate(TopicContentReference reference) {
    if (reference == null) {
      throw new IllegalArgumentException("Topic content reference is required");
    }
    validateLookup(reference.trackKey(), reference.topicKey());
    if (reference.contentReference() == null || reference.contentReference().isBlank()) {
      throw new IllegalArgumentException("Topic content reference is required");
    }
    if (reference.contentSha256() == null
        || !SHA_256.matcher(reference.contentSha256()).matches()) {
      throw new IllegalArgumentException("Topic content checksum is invalid");
    }
  }

  private boolean isKey(String value) {
    return value != null && KEY.matcher(value).matches();
  }
}
