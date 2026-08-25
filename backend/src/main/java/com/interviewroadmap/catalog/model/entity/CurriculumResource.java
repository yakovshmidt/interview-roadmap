package com.interviewroadmap.catalog.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.jspecify.annotations.Nullable;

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
      String id,
      String slug,
      String title,
      String summary,
      String articlePath,
      String quizPath,
      String outroPath,
      List<ProblemFile> items,
      List<ResourceFile> resources) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ProblemFile(
      String id,
      String type,
      int position,
      String requirement,
      String sourceGroup,
      String provider,
      String title,
      String url,
      @Nullable String note) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ResourceFile(
      String id,
      String type,
      int position,
      String requirement,
      String completionPolicy,
      String title,
      String url) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record QuizFile(
      int schemaVersion,
      String id,
      String title,
      String completionPolicy,
      List<QuizQuestionFile> questions) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record QuizQuestionFile(String id, String type, String prompt, String answer) {}
}
