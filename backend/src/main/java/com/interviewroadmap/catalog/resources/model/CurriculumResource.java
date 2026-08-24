package com.interviewroadmap.catalog.resources.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

public final class CurriculumResource {

  private CurriculumResource() {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Index(int schemaVersion, List<TrackReference> tracks) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record TrackReference(String path) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record TrackFile(
      int schemaVersion, String slug, String title, List<MaterialReference> materials) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record MaterialReference(String slug, String path, int position) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record MaterialFile(
      int schemaVersion,
      int version,
      String slug,
      String title,
      String summary,
      String articlePath,
      String outroPath) {}
}
