package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.repository.classpath.mapper.TopicContentResourceMapper;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;

public final class ClasspathTopicContentRepository implements TopicContentRepository {

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;
  private final TopicContentResourceMapper mapper;
  private final Map<TopicContentReference, TopicContent> contentByReference =
      new ConcurrentHashMap<>();

  ClasspathTopicContentRepository(
      ClasspathCurriculumReader reader,
      CurriculumResourceValidator validator,
      TopicContentResourceMapper mapper) {
    this.reader = reader;
    this.validator = validator;
    this.mapper = mapper;
  }

  @Override
  public TopicContent findContent(TopicContentReference reference) {
    return contentByReference.computeIfAbsent(reference, this::readContent);
  }

  private TopicContent readContent(TopicContentReference reference) {
    validator.validateClasspathLocation(reference);
    byte[] manifestBytes = reader.readBytes(reference.contentReference());
    if (!reader.sha256(manifestBytes).equals(reference.contentSha256())) {
      throw new IllegalStateException("Invalid curriculum resource: content checksum mismatch");
    }

    MaterialFile material =
        reader.readYaml(manifestBytes, reference.contentReference(), new TypeReference<>() {});
    validator.validate(reference, material);
    String materialDirectory = directoryOf(reference.contentReference());
    @Nullable QuizFile quiz =
        material.quizPath() == null
            ? null
            : reader.readYaml(
                materialDirectory + "/" + material.quizPath(), new TypeReference<QuizFile>() {});
    validator.validatedProblems(material);
    validator.validatedResources(material);
    validator.validatedQuestions(quiz);
    validator.validateUniqueContentIds(material, quiz);

    return mapper.toTopicContent(
        reference.trackKey(),
        material,
        quiz,
        reader.readText(materialDirectory + "/" + material.articlePath()),
        material.outroPath() == null
            ? null
            : reader.readText(materialDirectory + "/" + material.outroPath()));
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }
}
