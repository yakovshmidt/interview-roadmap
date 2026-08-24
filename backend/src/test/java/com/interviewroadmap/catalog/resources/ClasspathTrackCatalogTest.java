package com.interviewroadmap.catalog.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.application.TopicArticle;
import com.interviewroadmap.catalog.application.TopicArticleReference;
import com.interviewroadmap.catalog.application.Track;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClasspathTrackCatalogTest {

  private static final String ARRAYS_MANIFEST_PATH =
      "curriculum/algorithms/arrays-and-lists/v1/material.yaml";
  private static final String ARRAYS_MANIFEST_SHA256 =
      "1eb189261b98d651f343be1a93a7bb9ff754a3c7a2549249605383faa809dfcf";

  @Test
  void readsTheAlgorithmsTrackFromClasspathResources() {
    ClasspathTrackCatalog catalog =
        new ClasspathTrackCatalog(
            ClasspathTrackCatalogTest.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));

    List<Track> tracks = catalog.listTracks();

    assertThat(tracks)
        .singleElement()
        .satisfies(
            track -> {
              assertThat(track.slug()).isEqualTo("algorithms");
              assertThat(track.title()).isEqualTo("Algorithms");
              assertThat(track.topics())
                  .singleElement()
                  .satisfies(
                      topic -> {
                        assertThat(topic.slug()).isEqualTo("arrays-and-lists");
                        assertThat(topic.title()).isEqualTo("Arrays & Lists");
                        assertThat(topic.position()).isEqualTo(1);
                      });
            });
  }

  @Test
  void readsTheVersionedTopicArticleWithoutQuizAnswers() {
    ClasspathTrackCatalog catalog =
        new ClasspathTrackCatalog(
            ClasspathTrackCatalogTest.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));

    TopicArticle result = catalog.loadTopicArticle(arraysArticleReference());

    assertThat(result)
        .satisfies(
            article -> {
              assertThat(article.trackSlug()).isEqualTo("algorithms");
              assertThat(article.topicSlug()).isEqualTo("arrays-and-lists");
              assertThat(article.version()).isEqualTo(1);
              assertThat(article.title()).isEqualTo("Arrays & Lists");
              assertThat(article.articleMarkdown()).contains("## Arrays", "## What is a list?");
              assertThat(article.outroMarkdown()).contains("## Wrapping up");
            });
    assertThat(TopicArticle.class.getRecordComponents())
        .extracting(java.lang.reflect.RecordComponent::getName)
        .containsExactly(
            "trackSlug",
            "topicSlug",
            "version",
            "title",
            "summary",
            "articleMarkdown",
            "outroMarkdown");
  }

  @Test
  void rejectsAReferenceThatDoesNotMatchTheImmutableResourcePath() {
    ClasspathTrackCatalog catalog =
        new ClasspathTrackCatalog(
            ClasspathTrackCatalogTest.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));

    TopicArticleReference mismatchedReference =
        new TopicArticleReference(
            "algorithms", "arrays-and-lists", 2, ARRAYS_MANIFEST_PATH, ARRAYS_MANIFEST_SHA256);

    assertThatThrownBy(() -> catalog.loadTopicArticle(mismatchedReference))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("topic article resource path mismatch");
  }

  @Test
  void rejectsAResourceWhoseManifestChecksumDoesNotMatch() {
    ClasspathTrackCatalog catalog =
        new ClasspathTrackCatalog(
            ClasspathTrackCatalogTest.class.getClassLoader(), new ObjectMapper(new YAMLFactory()));
    TopicArticleReference mismatchedReference =
        new TopicArticleReference(
            "algorithms", "arrays-and-lists", 1, ARRAYS_MANIFEST_PATH, "0".repeat(64));

    assertThatThrownBy(() -> catalog.loadTopicArticle(mismatchedReference))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("manifest checksum mismatch");
  }

  @Test
  void rejectsMarkdownPathsOutsideTheVersionedMaterialDirectory() {
    String manifest =
        """
        schemaVersion: 1
        version: 1
        slug: arrays-and-lists
        title: Arrays & Lists
        summary: Learn the trade-offs.
        articlePath: ../private.md
        outroPath: outro.md
        """;
    ClasspathTrackCatalog catalog = catalogWith(Map.of(ARRAYS_MANIFEST_PATH, manifest));

    assertThatThrownBy(() -> catalog.loadTopicArticle(referenceFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe Markdown path");
  }

  @Test
  void failsClosedWhenAReferencedArticleIsMissing() {
    String manifest =
        """
        schemaVersion: 1
        version: 1
        slug: arrays-and-lists
        title: Arrays & Lists
        summary: Learn the trade-offs.
        articlePath: article.md
        outroPath: outro.md
        """;
    ClasspathTrackCatalog catalog = catalogWith(Map.of(ARRAYS_MANIFEST_PATH, manifest));

    assertThatThrownBy(() -> catalog.loadTopicArticle(referenceFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(
            "Missing curriculum resource: "
                + "curriculum/algorithms/arrays-and-lists/v1/article.md");
  }

  private TopicArticleReference arraysArticleReference() {
    return new TopicArticleReference(
        "algorithms", "arrays-and-lists", 1, ARRAYS_MANIFEST_PATH, ARRAYS_MANIFEST_SHA256);
  }

  private TopicArticleReference referenceFor(String manifest) {
    return new TopicArticleReference(
        "algorithms", "arrays-and-lists", 1, ARRAYS_MANIFEST_PATH, sha256(manifest));
  }

  private String sha256(String content) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new AssertionError(exception);
    }
  }

  @Test
  void rejectsUnsupportedSchemaVersions() {
    ClasspathTrackCatalog catalog = catalogWithIndex("schemaVersion: 2\ntracks: []\n");

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("schema version");
  }

  @Test
  void rejectsUnsafeResourcePaths() {
    ClasspathTrackCatalog catalog =
        catalogWithIndex("schemaVersion: 1\ntracks:\n  - path: ../application.yaml\n");

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsUnsafeMaterialPathsBeforeReadingThem() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: ../application.yaml
                    position: 1
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsTrackSlugThatDoesNotMatchItsIndexedDirectory() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: private
                title: Private track
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("track path mismatch");
  }

  @Test
  void rejectsIncompleteMaterialMetadata() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v1/material.yaml",
                """
                schemaVersion: 1
                version: 1
                slug: arrays-and-lists
                title: Arrays & Lists
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("blank text");
  }

  @Test
  void rejectsMaterialVersionThatDoesNotMatchItsPath() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v2/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v2/material.yaml",
                """
                schemaVersion: 1
                version: 1
                slug: arrays-and-lists
                title: Arrays & Lists
                summary: Learn the trade-offs.
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("material version path mismatch");
  }

  private ClasspathTrackCatalog catalogWithIndex(String indexYaml) {
    return catalogWith(Map.of("curriculum/index.yaml", indexYaml));
  }

  private ClasspathTrackCatalog catalogWith(Map<String, String> resources) {
    ClassLoader classLoader =
        new ClassLoader() {
          @Override
          public InputStream getResourceAsStream(String name) {
            String resource = resources.get(name);
            return resource == null
                ? null
                : new ByteArrayInputStream(resource.getBytes(StandardCharsets.UTF_8));
          }
        };

    return new ClasspathTrackCatalog(classLoader, new ObjectMapper(new YAMLFactory()));
  }
}
