package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;

public final class ClasspathTopicContentRepository implements TopicContentRepository {

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;

  ClasspathTopicContentRepository(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    this.reader = reader;
    this.validator = validator;
  }

  @Override
  public TopicArticle findArticle(TopicContentVersion version) {
    validator.validateClasspathLocation(version);
    byte[] manifestBytes = reader.readBytes(version.contentReference());
    if (!reader.sha256(manifestBytes).equals(version.contentSha256())) {
      throw new IllegalStateException("Invalid curriculum resource: content checksum mismatch");
    }

    MaterialFile material =
        reader.readYaml(manifestBytes, version.contentReference(), new TypeReference<>() {});
    validator.validate(version, material);
    String materialDirectory = directoryOf(version.contentReference());

    return new TopicArticle(
        version.trackSlug(),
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
