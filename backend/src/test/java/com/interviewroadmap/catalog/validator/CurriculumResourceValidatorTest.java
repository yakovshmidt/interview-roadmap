package com.interviewroadmap.catalog.validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ProblemFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizQuestionFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ResourceFile;
import java.util.List;
import org.junit.jupiter.api.Test;

class CurriculumResourceValidatorTest {

  private final CurriculumResourceValidator validator = new CurriculumResourceValidator();

  @Test
  void supportsRecommendedProblemsAndResources() {
    MaterialFile material = material("problem", "resource", "RECOMMENDED", "https://example.com");

    assertThat(validator.validatedProblems(material).getFirst().requirement())
        .isEqualTo(ContentRequirement.RECOMMENDED.name());
    assertThat(validator.validatedResources(material).getFirst().requirement())
        .isEqualTo(ContentRequirement.RECOMMENDED.name());
  }

  @Test
  void rejectsDuplicateIdsAcrossContentCategories() {
    MaterialFile material = material("duplicate", "duplicate", "REQUIRED", "https://example.com");
    QuizFile quiz = quiz("REVEAL", "MANUAL_REVIEW");
    validator.validatedProblems(material);
    validator.validatedResources(material);
    validator.validatedQuestions(quiz);

    assertThatThrownBy(() -> validator.validateUniqueContentIds(material, quiz))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("duplicate content id");
  }

  @Test
  void rejectsUnsafeProblemUrls() {
    MaterialFile material =
        material("problem", "resource", "REQUIRED", "javascript:alert('unsafe')");

    assertThatThrownBy(() -> validator.validatedProblems(material))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe external URL");
  }

  @Test
  void rejectsUnsupportedQuizValues() {
    QuizFile quiz = quiz("MULTIPLE_CHOICE", "SCORED");

    assertThatThrownBy(() -> validator.validatedQuestions(quiz))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("quiz completion policy");
  }

  private MaterialFile material(
      String problemId, String resourceId, String requirement, String problemUrl) {
    return new MaterialFile(
        1,
        1,
        "material",
        "topic",
        "Topic",
        "Topic summary",
        "article.md",
        "quiz.yaml",
        "outro.md",
        List.of(
            new ProblemFile(
                problemId,
                "PROBLEM",
                1,
                requirement,
                "Easy",
                "LEETCODE",
                "Problem",
                problemUrl,
                null)),
        List.of(
            new ResourceFile(
                resourceId,
                "LINK",
                1,
                requirement,
                "MANUAL",
                "Resource",
                "https://example.com/resource")));
  }

  private QuizFile quiz(String questionType, String completionPolicy) {
    return new QuizFile(
        1,
        "quiz",
        "Quiz",
        completionPolicy,
        List.of(new QuizQuestionFile("question", questionType, "Question?", "Answer.")));
  }
}
