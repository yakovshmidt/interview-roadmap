package com.interviewroadmap.catalog.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.application.TopicArticle;
import com.interviewroadmap.catalog.application.TopicArticleRevision;
import com.interviewroadmap.catalog.resources.validator.CurriculumResourceValidator;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClasspathTopicArticleCatalogTest {

  private static final String ARRAYS_CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/v1/material.yaml";
  private static final String ARRAYS_CONTENT_SHA256 =
      "1eb189261b98d651f343be1a93a7bb9ff754a3c7a2549249605383faa809dfcf";

  @Test
  void readsTheVersionedTopicArticleWithoutQuizAnswers() {
    ClasspathTopicArticleCatalog catalog =
        catalogWith(ClasspathTopicArticleCatalogTest.class.getClassLoader());

    TopicArticle result = catalog.loadTopicArticle(arraysArticleRevision());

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
  void rejectsARevisionThatDoesNotMatchTheContentReference() {
    ClasspathTopicArticleCatalog catalog =
        catalogWith(ClasspathTopicArticleCatalogTest.class.getClassLoader());
    TopicArticleRevision mismatchedRevision =
        new TopicArticleRevision(
            "algorithms", "arrays-and-lists", 2, ARRAYS_CONTENT_REFERENCE, ARRAYS_CONTENT_SHA256);

    assertThatThrownBy(() -> catalog.loadTopicArticle(mismatchedRevision))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("topic article content reference mismatch");
  }

  @Test
  void rejectsAResourceWhoseChecksumDoesNotMatch() {
    ClasspathTopicArticleCatalog catalog =
        catalogWith(ClasspathTopicArticleCatalogTest.class.getClassLoader());
    TopicArticleRevision mismatchedRevision =
        new TopicArticleRevision(
            "algorithms", "arrays-and-lists", 1, ARRAYS_CONTENT_REFERENCE, "0".repeat(64));

    assertThatThrownBy(() -> catalog.loadTopicArticle(mismatchedRevision))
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
    ClasspathTopicArticleCatalog catalog = catalogWith(Map.of(ARRAYS_CONTENT_REFERENCE, manifest));

    assertThatThrownBy(() -> catalog.loadTopicArticle(revisionFor(manifest)))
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
    ClasspathTopicArticleCatalog catalog = catalogWith(Map.of(ARRAYS_CONTENT_REFERENCE, manifest));

    assertThatThrownBy(() -> catalog.loadTopicArticle(revisionFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(
            "Missing curriculum resource: "
                + "curriculum/algorithms/arrays-and-lists/v1/article.md");
  }

  private TopicArticleRevision arraysArticleRevision() {
    return new TopicArticleRevision(
        "algorithms", "arrays-and-lists", 1, ARRAYS_CONTENT_REFERENCE, ARRAYS_CONTENT_SHA256);
  }

  private TopicArticleRevision revisionFor(String manifest) {
    return new TopicArticleRevision(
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

  private ClasspathTopicArticleCatalog catalogWith(Map<String, String> resources) {
    return catalogWith(classLoader(resources));
  }

  private ClasspathTopicArticleCatalog catalogWith(ClassLoader classLoader) {
    ClasspathCurriculumReader reader =
        new ClasspathCurriculumReader(classLoader, new ObjectMapper(new YAMLFactory()));
    return new ClasspathTopicArticleCatalog(reader, new CurriculumResourceValidator());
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
