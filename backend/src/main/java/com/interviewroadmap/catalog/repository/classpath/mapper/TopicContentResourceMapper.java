package com.interviewroadmap.catalog.repository.classpath.mapper;

import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ProblemFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizQuestionFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ResourceFile;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicProblem;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.model.entity.TopicQuizQuestion;
import com.interviewroadmap.catalog.model.entity.TopicResource;
import java.util.Comparator;

public final class TopicContentResourceMapper {

  public TopicContent toTopicContent(
      String trackSlug,
      MaterialFile material,
      QuizFile quiz,
      String articleMarkdown,
      String outroMarkdown) {
    TopicArticle article =
        new TopicArticle(
            trackSlug,
            material.slug(),
            material.version(),
            material.title(),
            material.summary(),
            articleMarkdown);
    return new TopicContent(
        article,
        material.items().stream()
            .sorted(Comparator.comparingInt(ProblemFile::position))
            .map(this::toProblem)
            .toList(),
        new TopicQuiz(
            quiz.id(),
            quiz.title(),
            quiz.completionPolicy(),
            quiz.questions().stream().map(this::toQuestion).toList()),
        outroMarkdown,
        material.resources().stream()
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
}
