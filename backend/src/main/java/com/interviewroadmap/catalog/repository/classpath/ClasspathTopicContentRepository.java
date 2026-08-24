package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.core.type.TypeReference;
import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ProblemFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizQuestionFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ResourceFile;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentVersion;
import com.interviewroadmap.catalog.model.entity.TopicProblem;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.model.entity.TopicQuizQuestion;
import com.interviewroadmap.catalog.model.entity.TopicResource;
import com.interviewroadmap.catalog.repository.TopicContentRepository;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.util.Comparator;
import java.util.List;

public final class ClasspathTopicContentRepository implements TopicContentRepository {

  private final ClasspathCurriculumReader reader;
  private final CurriculumResourceValidator validator;

  ClasspathTopicContentRepository(
      ClasspathCurriculumReader reader, CurriculumResourceValidator validator) {
    this.reader = reader;
    this.validator = validator;
  }

  @Override
  public TopicContent findContent(TopicContentVersion version) {
    validator.validateClasspathLocation(version);
    byte[] manifestBytes = reader.readBytes(version.contentReference());
    if (!reader.sha256(manifestBytes).equals(version.contentSha256())) {
      throw new IllegalStateException("Invalid curriculum resource: content checksum mismatch");
    }

    MaterialFile material =
        reader.readYaml(manifestBytes, version.contentReference(), new TypeReference<>() {});
    validator.validate(version, material);
    String materialDirectory = directoryOf(version.contentReference());
    QuizFile quiz =
        reader.readYaml(
            materialDirectory + "/" + material.quizPath(), new TypeReference<QuizFile>() {});
    List<ProblemFile> problems = validator.validatedProblems(material);
    List<ResourceFile> resources = validator.validatedResources(material);
    List<QuizQuestionFile> questions = validator.validatedQuestions(quiz);
    validator.validateUniqueContentIds(material, quiz);

    TopicArticle article =
        new TopicArticle(
            version.trackSlug(),
            material.slug(),
            material.version(),
            material.title(),
            material.summary(),
            reader.readText(materialDirectory + "/" + material.articlePath()));
    return new TopicContent(
        article,
        problems.stream()
            .sorted(Comparator.comparingInt(ProblemFile::position))
            .map(this::toProblem)
            .toList(),
        new TopicQuiz(
            quiz.id(),
            quiz.title(),
            quiz.completionPolicy(),
            questions.stream().map(this::toQuestion).toList()),
        reader.readText(materialDirectory + "/" + material.outroPath()),
        resources.stream()
            .sorted(Comparator.comparingInt(ResourceFile::position))
            .map(this::toResource)
            .toList());
  }

  private TopicProblem toProblem(ProblemFile problem) {
    return new TopicProblem(
        problem.id(),
        problem.position(),
        ContentRequirement.valueOf(problem.requirement()),
        problem.sourceGroup(),
        problem.provider(),
        problem.title(),
        problem.url(),
        problem.note());
  }

  private TopicQuizQuestion toQuestion(QuizQuestionFile question) {
    return new TopicQuizQuestion(
        question.id(), question.type(), question.prompt(), question.answer());
  }

  private TopicResource toResource(ResourceFile resource) {
    return new TopicResource(
        resource.id(),
        resource.position(),
        ContentRequirement.valueOf(resource.requirement()),
        resource.completionPolicy(),
        resource.title(),
        resource.url());
  }

  private String directoryOf(String path) {
    return path.substring(0, path.lastIndexOf('/'));
  }
}
