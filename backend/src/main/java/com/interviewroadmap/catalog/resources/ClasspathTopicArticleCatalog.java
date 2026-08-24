package com.interviewroadmap.catalog.resources;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.application.TopicArticle;
import com.interviewroadmap.catalog.application.TopicArticleCatalog;
import com.interviewroadmap.catalog.application.TopicArticleRevision;
import com.interviewroadmap.catalog.resources.model.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.resources.validator.CurriculumResourceValidator;

public final class ClasspathTopicArticleCatalog implements TopicArticleCatalog {

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;

  ClasspathTopicArticleCatalog(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    this.reader = reader;
    this.validator = validator;
  }

  @Override
  public TopicArticle loadTopicArticle(TopicArticleRevision revision) {
    validator.validate(revision);
    byte[] manifestBytes = reader.readBytes(revision.contentReference());
    if (!reader.sha256(manifestBytes).equals(revision.contentSha256())) {
      throw new IllegalStateException("Invalid curriculum resource: content checksum mismatch");
    }

    MaterialFile material =
        reader.readYaml(manifestBytes, revision.contentReference(), new TypeReference<>() {});
    validator.validate(revision, material);
    String materialDirectory = directoryOf(revision.contentReference());

    return new TopicArticle(
        revision.trackSlug(),
        material.slug(),
        material.version(),
        material.title(),
        material.summary(),
        reader.readText(materialDirectory + "/" + material.articlePath()),
        reader.readText(materialDirectory + "/" + material.outroPath()));
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }
}
