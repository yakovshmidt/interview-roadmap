package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewroadmap.catalog.application.PublicTopic;
import com.interviewroadmap.catalog.application.PublicTrack;
import com.interviewroadmap.catalog.application.PublicTrackCatalog;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class ClasspathPublicTrackCatalog implements PublicTrackCatalog {

  private static final String CURRICULUM_ROOT = "curriculum/";
  private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern RESOURCE_PATH =
      Pattern.compile("[a-z0-9][a-z0-9-]*(/[a-z0-9][a-z0-9-]*)*[.]yaml");

  private final ClassLoader classLoader;
  private final ObjectMapper yamlMapper;

  public ClasspathPublicTrackCatalog(ClassLoader classLoader, ObjectMapper yamlMapper) {
    this.classLoader = classLoader;
    this.yamlMapper = yamlMapper;
  }

  @Override
  public List<PublicTrack> listTracks() {
    CurriculumIndex index = read(CURRICULUM_ROOT + "index.yaml", new TypeReference<>() {});
    require(index.schemaVersion() == 1, "index schema version");
    require(index.tracks() != null && !index.tracks().isEmpty(), "index tracks");
    require(index.tracks().stream().allMatch(Objects::nonNull), "null track reference");
    requireUnique(index.tracks().stream().map(TrackReference::path).toList(), "track path");

    List<ReferencedTrack> tracks = index.tracks().stream().map(this::readTrack).toList();
    requireUnique(
        tracks.stream().map(referencedTrack -> referencedTrack.track().slug()).toList(),
        "track slug");
    return tracks.stream().map(this::toPublicTrack).toList();
  }

  private ReferencedTrack readTrack(TrackReference reference) {
    requireSafePath(reference.path());
    TrackFile track = read(CURRICULUM_ROOT + reference.path(), new TypeReference<TrackFile>() {});
    require(track.schemaVersion() == 1, "track schema version");
    requireSlug(track.slug());
    requireText(track.title());
    require(reference.path().equals(track.slug() + "/track.yaml"), "track path mismatch");
    return new ReferencedTrack(reference, track);
  }

  private PublicTrack toPublicTrack(ReferencedTrack referencedTrack) {
    TrackFile track = referencedTrack.track();
    require(track.materials() != null && !track.materials().isEmpty(), "track materials");
    require(track.materials().stream().allMatch(Objects::nonNull), "null material reference");
    require(
        track.materials().stream()
            .map(MaterialReference::position)
            .allMatch(position -> position > 0),
        "material position");
    requireUnique(
        track.materials().stream().map(MaterialReference::position).toList(), "material position");
    requireUnique(
        track.materials().stream().map(MaterialReference::slug).toList(), "material slug");
    requireUnique(
        track.materials().stream().map(MaterialReference::path).toList(), "material path");
    String trackDirectory =
        referencedTrack
            .reference()
            .path()
            .substring(0, referencedTrack.reference().path().lastIndexOf('/'));
    List<PublicTopic> topics =
        track.materials().stream()
            .sorted(Comparator.comparingInt(MaterialReference::position))
            .map(materialReference -> readTopic(trackDirectory, materialReference))
            .toList();

    return new PublicTrack(track.slug(), track.title(), topics);
  }

  private PublicTopic readTopic(String trackDirectory, MaterialReference reference) {
    requireSlug(reference.slug());
    requireSafePath(reference.path());
    require(reference.path().startsWith(reference.slug() + "/"), "material path mismatch");
    MaterialFile material =
        read(
            CURRICULUM_ROOT + trackDirectory + "/" + reference.path(),
            new TypeReference<MaterialFile>() {});
    require(material.version() > 0, "material version");
    require(reference.slug().equals(material.slug()), "material slug mismatch");
    require(
        reference.path().equals(material.slug() + "/v" + material.version() + "/material.yaml"),
        "material version path mismatch");
    return toPublicTopic(reference, material);
  }

  private PublicTopic toPublicTopic(MaterialReference reference, MaterialFile material) {
    require(material.schemaVersion() == 1, "material schema version");
    requireSlug(material.slug());
    requireText(material.title());
    requireText(material.summary());
    return new PublicTopic(
        material.slug(), material.title(), material.summary(), reference.position());
  }

  private void requireSafePath(String path) {
    require(path != null && RESOURCE_PATH.matcher(path).matches(), "unsafe resource path");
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

  private <T> T read(String path, TypeReference<T> type) {
    try (InputStream stream = classLoader.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing curriculum resource: " + path);
      }
      return yamlMapper.readValue(stream, type);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read curriculum resource: " + path, exception);
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record CurriculumIndex(int schemaVersion, List<TrackReference> tracks) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record TrackReference(String path) {}

  private record ReferencedTrack(TrackReference reference, TrackFile track) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record TrackFile(
      int schemaVersion, String slug, String title, List<MaterialReference> materials) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record MaterialReference(String slug, String path, int position) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record MaterialFile(
      int schemaVersion, int version, String slug, String title, String summary) {}
}
