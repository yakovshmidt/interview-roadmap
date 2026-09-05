package com.interviewroadmap.catalog.mapper;

import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicProblem;
import com.interviewroadmap.catalog.model.entity.TopicQuiz;
import com.interviewroadmap.catalog.model.entity.TopicQuizQuestion;
import com.interviewroadmap.catalog.model.entity.TopicResource;
import com.interviewroadmap.catalog.model.response.TopicArticlePreviewResponse;
import com.interviewroadmap.catalog.model.response.TopicContentPreviewResponse;
import com.interviewroadmap.catalog.model.response.TopicProblemPreviewResponse;
import com.interviewroadmap.catalog.model.response.TopicQuizPreviewResponse;
import com.interviewroadmap.catalog.model.response.TopicQuizQuestionPreviewResponse;
import com.interviewroadmap.catalog.model.response.TopicResourcePreviewResponse;
import org.springframework.stereotype.Component;

@Component
public class TopicContentPreviewResponseMapper {

  public TopicContentPreviewResponse toResponse(TopicContent content) {
    return new TopicContentPreviewResponse(
        toResponse(content.article()),
        content.problems().stream().map(this::toResponse).toList(),
        content.quiz() == null ? null : toResponse(content.quiz()),
        content.outroMarkdown(),
        content.resources().stream().map(this::toResponse).toList());
  }

  private TopicArticlePreviewResponse toResponse(TopicArticle article) {
    return new TopicArticlePreviewResponse(
        article.checkpointKey(), article.title(), article.summary(), article.articleMarkdown());
  }

  private TopicProblemPreviewResponse toResponse(TopicProblem problem) {
    return new TopicProblemPreviewResponse(
        problem.id(),
        problem.position(),
        problem.requirement().name(),
        problem.sourceGroup(),
        problem.provider(),
        problem.title(),
        problem.url(),
        problem.note());
  }

  private TopicQuizPreviewResponse toResponse(TopicQuiz quiz) {
    return new TopicQuizPreviewResponse(
        quiz.id(),
        quiz.title(),
        quiz.completionPolicy(),
        quiz.questions().stream().map(this::toResponse).toList());
  }

  private TopicQuizQuestionPreviewResponse toResponse(TopicQuizQuestion question) {
    return new TopicQuizQuestionPreviewResponse(
        question.id(), question.type(), question.prompt(), question.answer());
  }

  private TopicResourcePreviewResponse toResponse(TopicResource resource) {
    return new TopicResourcePreviewResponse(
        resource.id(),
        resource.position(),
        resource.requirement().name(),
        resource.completionPolicy(),
        resource.title(),
        resource.url());
  }
}
