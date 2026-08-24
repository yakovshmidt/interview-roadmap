package com.interviewroadmap.catalog.repository.classpath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClasspathTopicContentRepositoryTest {

  private static final String ARRAYS_CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/v1/material.yaml";
  private static final String ARRAYS_CONTENT_SHA256 =
      "1eb189261b98d651f343be1a93a7bb9ff754a3c7a2549249605383faa809dfcf";

  @Test
  void readsTheVersionedTopicArticleWithoutQuizAnswers() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());

    TopicArticle result = repository.findArticle(arraysContentVersion());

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
  void rejectsAContentVersionThatDoesNotMatchTheContentReference() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());
    TopicContentVersion mismatchedVersion =
        new TopicContentVersion(
            "algorithms", "arrays-and-lists", 2, ARRAYS_CONTENT_REFERENCE, ARRAYS_CONTENT_SHA256);

    assertThatThrownBy(() -> repository.findArticle(mismatchedVersion))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("topic content reference mismatch");
  }

  @Test
  void rejectsAResourceWhoseChecksumDoesNotMatch() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());
    TopicContentVersion mismatchedVersion =
        new TopicContentVersion(
            "algorithms", "arrays-and-lists", 1, ARRAYS_CONTENT_REFERENCE, "0".repeat(64));

    assertThatThrownBy(() -> repository.findArticle(mismatchedVersion))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("content checksum mismatch");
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
    ClasspathTopicContentRepository repository =
        repositoryWith(Map.of(ARRAYS_CONTENT_REFERENCE, manifest));

    assertThatThrownBy(() -> repository.findArticle(versionFor(manifest)))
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
    ClasspathTopicContentRepository repository =
        repositoryWith(Map.of(ARRAYS_CONTENT_REFERENCE, manifest));

    assertThatThrownBy(() -> repository.findArticle(versionFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(
            "Missing curriculum resource: "
                + "curriculum/algorithms/arrays-and-lists/v1/article.md");
  }

  private TopicContentVersion arraysContentVersion() {
    return new TopicContentVersion(
        "algorithms", "arrays-and-lists", 1, ARRAYS_CONTENT_REFERENCE, ARRAYS_CONTENT_SHA256);
  }

  private TopicContentVersion versionFor(String manifest) {
    return new TopicContentVersion(
        "algorithms", "arrays-and-lists", 1, ARRAYS_CONTENT_REFERENCE, sha256(manifest));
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

  private ClasspathTopicContentRepository repositoryWith(Map<String, String> resources) {
    return repositoryWith(classLoader(resources));
  }

  private ClasspathTopicContentRepository repositoryWith(ClassLoader classLoader) {
    ClasspathCurriculumReader reader =
        new ClasspathCurriculumReader(classLoader, new ObjectMapper(new YAMLFactory()));
    return new ClasspathTopicContentRepository(reader, new CurriculumResourceValidator());
  }

  private ClassLoader classLoader(Map<String, String> resources) {
    return new ClassLoader() {
      @Override
      public InputStream getResourceAsStream(String name) {
        String resource = resources.get(name);
        return resource == null
            ? null
            : new ByteArrayInputStream(resource.getBytes(StandardCharsets.UTF_8));
      }
    };
  }
}
