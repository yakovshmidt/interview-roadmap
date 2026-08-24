package com.interviewroadmap.catalog.validator;

import com.interviewroadmap.catalog.model.entity.CurriculumResource.Index;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.TrackReference;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class CurriculumResourceValidator {

  private static final String CURRICULUM_ROOT = "curriculum/";
  private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]*");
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
    requireSlug(track.slug());
    requireText(track.title());
    require(reference.path().equals(track.slug() + "/track.yaml"), "track path mismatch");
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
    requireUnique(
        track.materials().stream().map(MaterialReference::slug).toList(), "material slug");
    requireUnique(
        track.materials().stream().map(MaterialReference::path).toList(), "material path");
    return track.materials();
  }

  public void validate(MaterialReference reference) {
    require(reference != null, "missing material reference");
    requireSlug(reference.slug());
    requireSafeYamlPath(reference.path());
    require(reference.path().startsWith(reference.slug() + "/"), "material path mismatch");
  }

  public void validate(MaterialReference reference, MaterialFile material) {
    require(reference != null, "missing material reference");
    require(material != null, "missing material resource");
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() > 0, "material version");
    requireSlug(material.slug());
    requireText(material.title());
    requireText(material.summary());
    require(reference.slug().equals(material.slug()), "material slug mismatch");
    require(
        reference.path().equals(material.slug() + "/v" + material.version() + "/material.yaml"),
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
                        + version.trackSlug()
                        + "/"
                        + version.topicSlug()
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
    require(version.topicSlug().equals(material.slug()), "material slug mismatch");
    requireText(material.title());
    requireText(material.summary());
    requireSafeMarkdownPath(material.articlePath());
    requireSafeMarkdownPath(material.outroPath());
    require(!material.articlePath().equals(material.outroPath()), "duplicate article path");
  }

  public void validateTrackSlugs(List<TrackFile> tracks) {
    require(tracks != null, "missing tracks");
    require(tracks.stream().allMatch(Objects::nonNull), "null track resource");
    requireUnique(tracks.stream().map(TrackFile::slug).toList(), "track slug");
  }

  private void requireSafeYamlPath(String path) {
    require(path != null && YAML_PATH.matcher(path).matches(), "unsafe resource path");
  }

  private void requireSafeMarkdownPath(String path) {
    require(path != null && MARKDOWN_PATH.matcher(path).matches(), "unsafe Markdown path");
  }

  private void requireSlug(String value) {
    require(value != null && SLUG.matcher(value).matches(), "invalid slug");
  }

  private void requireText(String value) {
    require(value != null && !value.isBlank(), "blank text");
  }

  private void requireUnique(List<?> values, String name) {
    require(values.stream().allMatch(Objects::nonNull), "null " + name);
    require(Set.copyOf(values).size() == values.size(), "duplicate " + name);
  }

  private void require(boolean condition, String message) {
    if (!condition) {
      throw new IllegalStateException("Invalid curriculum resource: " + message);
    }
  }
}
