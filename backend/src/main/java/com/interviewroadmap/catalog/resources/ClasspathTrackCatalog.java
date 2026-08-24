package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewroadmap.catalog.application.Topic;
import com.interviewroadmap.catalog.application.TopicArticle;
import com.interviewroadmap.catalog.application.TopicArticleCatalog;
import com.interviewroadmap.catalog.application.TopicArticleReference;
import com.interviewroadmap.catalog.application.Track;
import com.interviewroadmap.catalog.application.TrackCatalog;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class ClasspathTrackCatalog implements TrackCatalog, TopicArticleCatalog {

  private static final String CURRICULUM_ROOT = "curriculum/";
  private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]*");
  private static final Pattern RESOURCE_PATH =
      Pattern.compile("[a-z0-9][a-z0-9-]*(/[a-z0-9][a-z0-9-]*)*[.]yaml");
  private static final Pattern MARKDOWN_PATH = Pattern.compile("[a-z0-9][a-z0-9-]*[.]md");
  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  private final ClassLoader classLoader;
  private final ObjectMapper yamlMapper;

  public ClasspathTrackCatalog(ClassLoader classLoader, ObjectMapper yamlMapper) {
    this.classLoader = classLoader;
    this.yamlMapper = yamlMapper;
  }

  @Override
  public List<Track> listTracks() {
    return readTracks().stream().map(this::toTrack).toList();
  }

  @Override
  public TopicArticle loadTopicArticle(TopicArticleReference reference) {
    validate(reference);
    byte[] manifestBytes = readBytes(reference.resourcePath());
    require(sha256(manifestBytes).equals(reference.manifestSha256()), "manifest checksum mismatch");
    MaterialFile material =
        read(manifestBytes, reference.resourcePath(), new TypeReference<MaterialFile>() {});
    validate(reference, material);
    requireSafeMarkdownPath(material.articlePath());
    requireSafeMarkdownPath(material.outroPath());
    require(!material.articlePath().equals(material.outroPath()), "duplicate article path");
    String materialDirectory = directoryOf(reference.resourcePath());

    return new TopicArticle(
        reference.trackSlug(),
        material.slug(),
        material.version(),
        material.title(),
        material.summary(),
        readText(materialDirectory + "/" + material.articlePath()),
        readText(materialDirectory + "/" + material.outroPath()));
  }

  private List<ReferencedTrack> readTracks() {
    CurriculumIndex index = read(CURRICULUM_ROOT + "index.yaml", new TypeReference<>() {});
    require(index.schemaVersion() == 1, "index schema version");
    require(index.tracks() != null && !index.tracks().isEmpty(), "index tracks");
    require(index.tracks().stream().allMatch(Objects::nonNull), "null track reference");
    requireUnique(index.tracks().stream().map(TrackReference::path).toList(), "track path");

    List<ReferencedTrack> tracks = index.tracks().stream().map(this::readTrack).toList();
    requireUnique(
        tracks.stream().map(referencedTrack -> referencedTrack.track().slug()).toList(),
        "track slug");
    return tracks;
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

  private Track toTrack(ReferencedTrack referencedTrack) {
    TrackFile track = referencedTrack.track();
    List<MaterialReference> materials = validatedMaterials(track);
    String trackDirectory = directoryOf(referencedTrack.reference().path());
    List<Topic> topics =
        materials.stream()
            .sorted(Comparator.comparingInt(MaterialReference::position))
            .map(materialReference -> readTopic(trackDirectory, materialReference))
            .toList();

    return new Track(track.slug(), track.title(), topics);
  }

  private List<MaterialReference> validatedMaterials(TrackFile track) {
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
    return track.materials();
  }

  private Topic readTopic(String trackDirectory, MaterialReference reference) {
    ReferencedMaterial referencedMaterial = readMaterial(trackDirectory, reference);
    MaterialFile material = referencedMaterial.material();
    return new Topic(material.slug(), material.title(), material.summary(), reference.position());
  }

  private ReferencedMaterial readMaterial(String trackDirectory, MaterialReference reference) {
    requireSlug(reference.slug());
    requireSafePath(reference.path());
    require(reference.path().startsWith(reference.slug() + "/"), "material path mismatch");
    String materialDirectory = trackDirectory + "/" + directoryOf(reference.path());
    MaterialFile material =
        read(
            CURRICULUM_ROOT + trackDirectory + "/" + reference.path(),
            new TypeReference<MaterialFile>() {});
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() > 0, "material version");
    requireSlug(material.slug());
    requireText(material.title());
    requireText(material.summary());
    require(reference.slug().equals(material.slug()), "material slug mismatch");
    require(
        reference.path().equals(material.slug() + "/v" + material.version() + "/material.yaml"),
        "material version path mismatch");
    return new ReferencedMaterial(CURRICULUM_ROOT + materialDirectory, material);
  }

  private void requireSafePath(String path) {
    require(path != null && RESOURCE_PATH.matcher(path).matches(), "unsafe resource path");
  }

  private void requireSafeMarkdownPath(String path) {
    require(path != null && MARKDOWN_PATH.matcher(path).matches(), "unsafe Markdown path");
  }

  private void validate(TopicArticleReference reference) {
    require(reference != null, "missing topic article reference");
    requireSlug(reference.trackSlug());
    requireSlug(reference.topicSlug());
    require(reference.version() > 0, "topic article version");
    require(
        reference.resourcePath() != null
            && reference
                .resourcePath()
                .equals(
                    CURRICULUM_ROOT
                        + reference.trackSlug()
                        + "/"
                        + reference.topicSlug()
                        + "/v"
                        + reference.version()
                        + "/material.yaml"),
        "topic article resource path mismatch");
    require(
        reference.manifestSha256() != null && SHA_256.matcher(reference.manifestSha256()).matches(),
        "invalid manifest checksum");
  }

  private void validate(TopicArticleReference reference, MaterialFile material) {
    require(material.schemaVersion() == 1, "material schema version");
    require(material.version() == reference.version(), "material version mismatch");
    require(reference.topicSlug().equals(material.slug()), "material slug mismatch");
    requireText(material.title());
    requireText(material.summary());
  }

  private void requireSlug(String value) {
    require(isSlug(value), "invalid slug");
  }

  private boolean isSlug(String value) {
    return value != null && SLUG.matcher(value).matches();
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
    return read(readBytes(path), path, type);
  }

  private <T> T read(byte[] content, String path, TypeReference<T> type) {
    try {
      return yamlMapper.readValue(content, type);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read curriculum resource: " + path, exception);
    }
  }

  private byte[] readBytes(String path) {
    try (InputStream stream = classLoader.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing curriculum resource: " + path);
      }
      return stream.readAllBytes();
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read curriculum resource: " + path, exception);
    }
  }

  private String readText(String path) {
    String content = new String(readBytes(path), StandardCharsets.UTF_8);
    requireText(content);
    return content;
  }

  private String sha256(byte[] content) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable", exception);
    }
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record CurriculumIndex(int schemaVersion, List<TrackReference> tracks) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record TrackReference(String path) {}

  private record ReferencedTrack(TrackReference reference, TrackFile track) {}

  private record ReferencedMaterial(String directory, MaterialFile material) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record TrackFile(
      int schemaVersion, String slug, String title, List<MaterialReference> materials) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record MaterialReference(String slug, String path, int position) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record MaterialFile(
      int schemaVersion,
      int version,
      String slug,
      String title,
      String summary,
      String articlePath,
      String outroPath) {}
}
