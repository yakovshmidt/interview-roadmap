package com.interviewroadmap.catalog.repository.classpath.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.MaterialFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.ProblemFile;
import com.interviewroadmap.catalog.model.entity.CurriculumResource.QuizFile;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicProblem;
import java.util.List;
import org.junit.jupiter.api.Test;

class TopicContentResourceMapperTest {

  private final TopicContentResourceMapper mapper = new TopicContentResourceMapper();

  @Test
  void mapsArticleAndOrdersEveryProblemField() {
    MaterialFile material =
        new MaterialFile(
            1,
            "material-arrays",
            "arrays",
            "Arrays",
            "Array summary",
            "article.md",
            "quiz.yaml",
            "outro.md",
            List.of(
                problem("second", 2, "OPTIONAL", "Medium", "Second", null),
                problem("first", 1, "RECOMMENDED", "Easy", "First", "Read the hint.")),
            List.of());
    QuizFile quiz = new QuizFile(1, "quiz", "Quiz", "MANUAL_REVIEW", List.of());

    TopicContent result =
        mapper.toTopicContent("algorithms", material, quiz, "Article body", "Outro body");

    assertThat(result.article())
        .isEqualTo(
            new TopicArticle(
                "material-arrays",
                "algorithms",
                "arrays",
                "Arrays",
                "Array summary",
                "Article body"));
    assertThat(result.problems())
        .containsExactly(
            new TopicProblem(
                "first",
                1,
                ContentRequirement.RECOMMENDED,
                "Easy",
                "LEETCODE",
                "First",
                "https://example.com/first",
                "Read the hint."),
            new TopicProblem(
                "second",
                2,
                ContentRequirement.OPTIONAL,
                "Medium",
                "LEETCODE",
                "Second",
                "https://example.com/second",
                null));
  }

  @Test
  void mapsAReadingOnlyArticle() {
    MaterialFile material =
        new MaterialFile(
            1,
            "material-leetcode",
            "leetcode-problem-solving",
            "How to solve LeetCode problems effectively",
            "A repeatable problem-solving process.",
            "article.md",
            null,
            null,
            List.of(),
            List.of());

    TopicContent result = mapper.toTopicContent("algorithms", material, null, "Article body", null);

    assertThat(result.article())
        .isEqualTo(
            new TopicArticle(
                "material-leetcode",
                "algorithms",
                "leetcode-problem-solving",
                "How to solve LeetCode problems effectively",
                "A repeatable problem-solving process.",
                "Article body"));
    assertThat(result.problems()).isEmpty();
    assertThat(result.quiz()).isNull();
    assertThat(result.outroMarkdown()).isNull();
    assertThat(result.resources()).isEmpty();
  }

  private ProblemFile problem(
      String id, int position, String requirement, String sourceGroup, String title, String note) {
    return new ProblemFile(
        id,
        "PROBLEM",
        position,
        requirement,
        sourceGroup,
        "LEETCODE",
        title,
        "https://example.com/" + id,
        note);
  }
}
