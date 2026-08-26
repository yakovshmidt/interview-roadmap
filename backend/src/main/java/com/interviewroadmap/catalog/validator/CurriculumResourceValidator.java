package com.interviewroadmap.catalog.validator;

import com.interviewroadmap.catalog.model.entity.CurriculumResource.Index;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ProblemFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizQuestionFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ResourceFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackReference;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class CurriculumResourceValidator {

  private static final String CURRICULUM_ROOT = "curriculum/";
  private static final Pattern KEY = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern YAML_PATH =
      Pattern.compile("[a-z0-9][a-z0-9-]*(/[a-z0-9][a-z0-9-]*)*[.]yaml");
  private static final Pattern MARKDOWN_PATH = Pattern.compile("[a-z0-9][a-z0-9-]*[.]md");

  public void validate(Index index) {
    require(index != null, "missing curriculum index");
    require(index.schemaVersion() == 1, "index schema version");
    require(index.tracks() != null && !index.tracks().isEmpty(), "index tracks");
    require(index.tracks().stream().allMatch(Objects::nonNull), "null track reference");
    requireUnique(index.tracks().stream().map(TrackReference::path).toList(), "track path");
  }

  public void validate(TrackReference reference) {
    require(reference != null, "missing track reference");
    requireSafeYamlPath(reference.path());
  }

  public void validate(TrackReference reference, TrackFile track) {
    require(reference != null, "missing track reference");
    require(track != null, "missing track resource");
    require(track.schemaVersion() == 1, "track schema version");
    requireKey(track.key());
    requireText(track.title());
    require(reference.path().equals(track.key() + "/track.yaml"), "track path mismatch");
  }

  public List<MaterialReference> validatedMaterials(TrackFile track) {
    require(track != null, "missing track resource");
    require(track.materials() != null && !track.materials().isEmpty(), "track materials");
    require(track.materials().stream().allMatch(Objects::nonNull), "null material reference");
    require(
        track.materials().stream().map(MaterialReference::position).allMatch(value -> value > 0),
        "material position");
    requireUnique(
        track.materials().stream().map(MaterialReference::position).toList(), "material position");
    requireUnique(track.materials().stream().map(MaterialReference::key).toList(), "material key");
    requireUnique(
        track.materials().stream().map(MaterialReference::path).toList(), "material path");
    return track.materials();
  }

  public void validate(MaterialReference reference) {
    require(reference != null, "missing material reference");
    requireKey(reference.key());
    requireSafeYamlPath(reference.path());
    require(reference.path().startsWith(reference.key() + "/"), "material path mismatch");
  }

  public void validate(MaterialReference reference, MaterialFile material) {
    require(reference != null, "missing material reference");
    require(material != null, "missing material resource");
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() > 0, "material version");
    requireKey(material.key());
    requireText(material.title());
    requireText(material.summary());
    require(reference.key().equals(material.key()), "material key mismatch");
    require(
        reference.path().equals(material.key() + "/v" + material.version() + "/material.yaml"),
        "material version path mismatch");
  }

  public void validateClasspathLocation(TopicContentVersion version) {
    require(version != null, "missing topic content version");
    require(
        version.contentReference() != null
            && version
                .contentReference()
                .equals(
                    CURRICULUM_ROOT
                        + version.trackKey()
                        + "/"
                        + version.topicKey()
                        + "/v"
                        + version.version()
                        + "/material.yaml"),
        "topic content reference mismatch");
  }

  public void validate(TopicContentVersion version, MaterialFile material) {
    require(version != null, "missing topic content version");
    require(material != null, "missing material resource");
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() == version.version(), "material version mismatch");
    require(version.topicKey().equals(material.key()), "material key mismatch");
    requireText(material.title());
    requireText(material.summary());
    requireKey(material.id());
    requireSafeMarkdownPath(material.articlePath());
    if (material.quizPath() != null) {
      requireSafeYamlPath(material.quizPath());
    }
    if (material.outroPath() != null) {
      requireSafeMarkdownPath(material.outroPath());
      require(!material.articlePath().equals(material.outroPath()), "duplicate article path");
    }
  }

  public List<ProblemFile> validatedProblems(MaterialFile material) {
    require(material != null, "missing material resource");
    require(material.items() != null, "material problems");
    require(material.items().stream().allMatch(Objects::nonNull), "null material problem");
    material.items().forEach(this::validate);
    requireOrdered(material.items().stream().map(ProblemFile::position).toList(), "problem");
    requireUnique(material.items().stream().map(ProblemFile::id).toList(), "problem id");
    return material.items();
  }

  public List<ResourceFile> validatedResources(MaterialFile material) {
    require(material != null, "missing material resource");
    require(material.resources() != null, "material resources");
    require(material.resources().stream().allMatch(Objects::nonNull), "null material resource");
    material.resources().forEach(this::validate);
    requireOrdered(material.resources().stream().map(ResourceFile::position).toList(), "resource");
    requireUnique(material.resources().stream().map(ResourceFile::id).toList(), "resource id");
    return material.resources();
  }

  public List<QuizQuestionFile> validatedQuestions(@Nullable QuizFile quiz) {
    if (quiz == null) {
      return List.of();
    }
    require(quiz != null, "missing quiz resource");
    require(quiz.schemaVersion() == 1, "quiz schema version");
    requireKey(quiz.id());
    requireText(quiz.title());
    requireValue(quiz.completionPolicy(), "MANUAL_REVIEW", "quiz completion policy");
    require(quiz.questions() != null && !quiz.questions().isEmpty(), "quiz questions");
    require(quiz.questions().stream().allMatch(Objects::nonNull), "null quiz question");
    quiz.questions().forEach(this::validate);
    requireUnique(quiz.questions().stream().map(QuizQuestionFile::id).toList(), "quiz question id");
    return quiz.questions();
  }

  public void validateUniqueContentIds(MaterialFile material, @Nullable QuizFile quiz) {
    List<String> ids =
        java.util.stream.Stream.of(
                material.items().stream().map(ProblemFile::id),
                material.resources().stream().map(ResourceFile::id),
                java.util.stream.Stream.of(material.id()),
                quiz == null
                    ? java.util.stream.Stream.<String>empty()
                    : java.util.stream.Stream.of(quiz.id()),
                quiz == null
                    ? java.util.stream.Stream.<String>empty()
                    : quiz.questions().stream().map(QuizQuestionFile::id))
            .flatMap(stream -> stream)
            .toList();
    requireUnique(ids, "content id");
  }

  public void validateTrackKeys(List<TrackFile> tracks) {
    require(tracks != null, "missing tracks");
    require(tracks.stream().allMatch(Objects::nonNull), "null track resource");
    requireUnique(tracks.stream().map(TrackFile::key).toList(), "track key");
  }

  private void requireSafeYamlPath(String path) {
    require(path != null && YAML_PATH.matcher(path).matches(), "unsafe resource path");
  }

  private void requireSafeMarkdownPath(String path) {
    require(path != null && MARKDOWN_PATH.matcher(path).matches(), "unsafe Markdown path");
  }

  private void validate(ProblemFile problem) {
    requireKey(problem.id());
    requireValue(problem.type(), "PROBLEM", "problem type");
    require(problem.position() > 0, "problem position");
    requireOneOf(
        problem.requirement(),
        Set.of("REQUIRED", "RECOMMENDED", "OPTIONAL"),
        "problem requirement");
    requireText(problem.sourceGroup());
    requireText(problem.provider());
    requireText(problem.title());
    requireHttpsUrl(problem.url());
    require(problem.note() == null || !problem.note().isBlank(), "blank problem note");
  }

  private void validate(ResourceFile resource) {
    requireKey(resource.id());
    requireValue(resource.type(), "LINK", "resource type");
    require(resource.position() > 0, "resource position");
    requireOneOf(
        resource.requirement(),
        Set.of("REQUIRED", "RECOMMENDED", "OPTIONAL"),
        "resource requirement");
    requireValue(resource.completionPolicy(), "MANUAL", "resource completion policy");
    requireText(resource.title());
    requireHttpsUrl(resource.url());
  }

  private void validate(QuizQuestionFile question) {
    requireKey(question.id());
    requireValue(question.type(), "REVEAL", "quiz question type");
    requireText(question.prompt());
    requireText(question.answer());
  }

  private void requireKey(String value) {
    require(value != null && KEY.matcher(value).matches(), "invalid key");
  }

  private void requireText(String value) {
    require(value != null && !value.isBlank(), "blank text");
  }

  private void requireUnique(List<?> values, String name) {
    require(values.stream().allMatch(Objects::nonNull), "null " + name);
    require(Set.copyOf(values).size() == values.size(), "duplicate " + name);
  }

  private void requireOrdered(List<Integer> positions, String name) {
    require(positions.stream().allMatch(position -> position > 0), name + " position");
    requireUnique(positions, name + " position");
  }

  private void requireValue(String actual, String expected, String name) {
    require(expected.equals(actual), "invalid " + name);
  }

  private void requireOneOf(String actual, Set<String> allowed, String name) {
    require(allowed.contains(actual), "invalid " + name);
  }

  private void requireHttpsUrl(String value) {
    require(value != null && !value.isBlank(), "unsafe external URL");
    try {
      URI uri = URI.create(value);
      require(
          "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null,
          "unsafe external URL");
    } catch (IllegalArgumentException exception) {
      throw new IllegalStateException(
          "Invalid curriculum resource: unsafe external URL", exception);
    }
  }

  private void require(boolean condition, String message) {
    if (!condition) {
      throw new IllegalStateException("Invalid curriculum resource: " + message);
    }
  }
}
