package com.interviewroadmap.catalog.resources.validator;

import com.interviewroadmap.catalog.application.TopicArticleRevision;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.Index;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.MaterialReference;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.TrackFile;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.TrackReference;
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
  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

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

  public void validate(TopicArticleRevision revision) {
    require(revision != null, "missing topic article revision");
    requireSlug(revision.trackSlug());
    requireSlug(revision.topicSlug());
    require(revision.version() > 0, "topic article version");
    require(
        revision.contentReference() != null
            && revision
                .contentReference()
                .equals(
                    CURRICULUM_ROOT
                        + revision.trackSlug()
                        + "/"
                        + revision.topicSlug()
                        + "/v"
                        + revision.version()
                        + "/material.yaml"),
        "topic article content reference mismatch");
    require(
        revision.contentSha256() != null && SHA_256.matcher(revision.contentSha256()).matches(),
        "invalid content checksum");
  }

  public void validate(TopicArticleRevision revision, MaterialFile material) {
    require(revision != null, "missing topic article revision");
    require(material != null, "missing material resource");
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() == revision.version(), "material version mismatch");
    require(revision.topicSlug().equals(material.slug()), "material slug mismatch");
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
