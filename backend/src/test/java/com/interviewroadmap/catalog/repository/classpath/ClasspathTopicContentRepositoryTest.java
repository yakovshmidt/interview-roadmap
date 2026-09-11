package com.interviewroadmap.catalog.repository.classpath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.model.entity.ContentRequirement;
import com.interviewroadmap.catalog.model.entity.TopicArticle;
import com.interviewroadmap.catalog.model.entity.TopicContent;
import com.interviewroadmap.catalog.model.entity.TopicContentReference;
import com.interviewroadmap.catalog.repository.classpath.mapper.TopicContentResourceMapper;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class ClasspathTopicContentRepositoryTest {

  private static final String ARRAYS_CONTENT_REFERENCE =
      "curriculum/algorithms/arrays-and-lists/material.yaml";
  private static final String ARRAYS_CONTENT_SHA256 =
      "7af51de185c76370dbefed636c850934adfa6c0d1555d76c44486fe4e8bfc92b";

  @Test
  void readsTheCompleteTopicContentInLearnerOrder() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());

    TopicContent result = repository.findContent(arraysContentReference());

    assertThat(result.article())
        .satisfies(
            article -> {
              assertThat(article.trackKey()).isEqualTo("algorithms");
              assertThat(article.topicKey()).isEqualTo("arrays-and-lists");
              assertThat(article.title()).isEqualTo("Arrays & Lists");
              assertThat(article.articleMarkdown()).contains("## Arrays", "## What is a list?");
            });
    assertThat(result.problems())
        .hasSize(19)
        .isSortedAccordingTo(java.util.Comparator.comparingInt(problem -> problem.position()));
    assertThat(result.problems())
        .filteredOn(problem -> problem.requirement() == ContentRequirement.REQUIRED)
        .hasSize(16);
    assertThat(result.problems().getFirst().id())
        .isEqualTo("problem-remove-duplicates-from-sorted-array");
    assertThat(result.quiz().questions())
        .extracting(
            question -> question.id(),
            question -> question.type(),
            question -> question.prompt(),
            question -> question.answer())
        .containsExactly(
            tuple(
                "quiz-array-access",
                "REVEAL",
                "What is the time complexity of accessing arr[k] in an array?",
                "O(1)"),
            tuple(
                "quiz-array-insert",
                "REVEAL",
                "What is the time complexity of inserting at index i in a dynamic array?",
                "O(N)"),
            tuple(
                "quiz-list-delete-first",
                "REVEAL",
                "What is the time complexity of deleting the first node in a linked list?",
                "O(1)"),
            tuple(
                "quiz-memory-efficiency",
                "REVEAL",
                "Which data structure is more memory efficient: an array or a linked list?",
                "It depends on the context."));
    assertThat(result.outroMarkdown())
        .isEqualTo(
            """
            ## Wrapping up

            Arrays and lists appear everywhere in coding interviews. Arrays shine when you need fast
            indexing and cache-friendly traversal. Linked lists trade that random access for flexible
            insertion and deletion when the relevant node is already known.

            Master these trade-offs and you will have the foundation for more advanced structures,
            including stacks, queues, heaps, and hash maps.
            """);
    assertThat(result.resources())
        .extracting(
            resource -> resource.id(),
            resource -> resource.position(),
            resource -> resource.requirement(),
            resource -> resource.completionPolicy(),
            resource -> resource.title(),
            resource -> resource.url())
        .containsExactly(
            tuple(
                "resource-arrays-101",
                1,
                ContentRequirement.OPTIONAL,
                "MANUAL",
                "LeetCode — Arrays 101",
                "https://leetcode.com/explore/featured/card/fun-with-arrays/"),
            tuple(
                "resource-linked-list",
                2,
                ContentRequirement.OPTIONAL,
                "MANUAL",
                "LeetCode — Linked List",
                "https://leetcode.com/explore/learn/card/linked-list/"),
            tuple(
                "resource-array-data-structure",
                3,
                ContentRequirement.OPTIONAL,
                "MANUAL",
                "Array Data Structure",
                "https://www.geeksforgeeks.org/dsa/introduction-to-arrays-data-structure-and-algorithm-tutorials/"),
            tuple(
                "resource-linked-list-structure",
                4,
                ContentRequirement.OPTIONAL,
                "MANUAL",
                "Linked List Structure",
                "https://www.geeksforgeeks.org/dsa/linked-list-data-structure/"));
    assertThat(TopicContent.class.getRecordComponents())
        .extracting(java.lang.reflect.RecordComponent::getName)
        .containsExactly("article", "problems", "quiz", "outroMarkdown", "resources");
    assertThat(TopicArticle.class.getRecordComponents())
        .extracting(java.lang.reflect.RecordComponent::getName)
        .containsExactly(
            "checkpointKey", "trackKey", "topicKey", "title", "summary", "articleMarkdown");
  }

  @Test
  void cachesValidatedImmutableContentByReference() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());
    TopicContentReference reference = arraysContentReference();

    TopicContent first = repository.findContent(reference);
    TopicContent second = repository.findContent(reference);

    assertThat(second).isSameAs(first);
  }

  @Test
  void readsEveryStructuredPracticeListThroughTheChecksumBoundary() throws IOException {
    Map<String, Integer> expectedProblemCounts =
        Map.of(
            "backtracking", 7,
            "graphs", 12,
            "greedy", 9,
            "heap-priority-queue", 13,
            "map", 13,
            "stack-and-queue", 29,
            "trees", 13,
            "tries", 7);
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());

    for (Map.Entry<String, Integer> expected : expectedProblemCounts.entrySet()) {
      String topicKey = expected.getKey();
      String contentReference = "curriculum/algorithms/" + topicKey + "/material.yaml";
      String manifest =
          new ClassPathResource(contentReference).getContentAsString(StandardCharsets.UTF_8);
      TopicContent result =
          repository.findContent(
              new TopicContentReference(
                  "algorithms", topicKey, contentReference, sha256(manifest)));

      assertThat(result.problems())
          .hasSize(expected.getValue())
          .isSortedAccordingTo(java.util.Comparator.comparingInt(problem -> problem.position()));
      assertThat(result.problems())
          .allSatisfy(
              problem -> {
                assertThat(problem.provider()).isEqualTo("LEETCODE");
                assertThat(problem.url()).startsWith("https://leetcode.com/problems/");
              });
    }
  }

  @Test
  void readsEveryStructuredResourceListThroughTheChecksumBoundary() throws IOException {
    Map<String, Integer> expectedResourceCounts = Map.of("graphs", 3, "time-complexity", 5);
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());

    for (Map.Entry<String, Integer> expected : expectedResourceCounts.entrySet()) {
      String topicKey = expected.getKey();
      String contentReference = "curriculum/algorithms/" + topicKey + "/material.yaml";
      String manifest =
          new ClassPathResource(contentReference).getContentAsString(StandardCharsets.UTF_8);
      TopicContent result =
          repository.findContent(
              new TopicContentReference(
                  "algorithms", topicKey, contentReference, sha256(manifest)));

      assertThat(result.resources())
          .hasSize(expected.getValue())
          .isSortedAccordingTo(java.util.Comparator.comparingInt(resource -> resource.position()));
      assertThat(result.resources())
          .extracting(
              resource -> resource.id(),
              resource -> resource.position(),
              resource -> resource.requirement(),
              resource -> resource.completionPolicy(),
              resource -> resource.title(),
              resource -> resource.url())
          .containsExactlyElementsOf(expectedResourcesFor(topicKey));
    }
  }

  private static List<org.assertj.core.groups.Tuple> expectedResourcesFor(String topicKey) {
    return switch (topicKey) {
      case "graphs" ->
          List.of(
              tuple(
                  "resource-bellman-ford-algorithm",
                  1,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Bellman-Ford Algorithm",
                  "https://www.geeksforgeeks.org/dsa/bellman-ford-algorithm-dp-23/"),
              tuple(
                  "resource-floyd-warshall-algorithm",
                  2,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Floyd Warshall Algorithm",
                  "https://www.geeksforgeeks.org/dsa/floyd-warshall-algorithm-dp-16/"),
              tuple(
                  "resource-introduction-to-disjoint-set-union-find-data-structure",
                  3,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Introduction to Disjoint Set (Union-Find Data Structure)",
                  "https://www.geeksforgeeks.org/dsa/introduction-to-disjoint-set-data-structure-or-union-find-algorithm/"));
      case "time-complexity" ->
          List.of(
              tuple(
                  "resource-big-o-notation-o-analysis",
                  1,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Big O Notation (O) Analysis",
                  "https://www.geeksforgeeks.org/analysis-algorithms-big-o-analysis/"),
              tuple(
                  "resource-big-o-notation-o-cheatsheet",
                  2,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Big O Notation (O) Cheatsheet",
                  "https://www.bigocheatsheet.com/"),
              tuple(
                  "resource-amortized-analysis-on-dynamic-array",
                  3,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Amortized Analysis on Dynamic Array",
                  "https://www.naukri.com/code360/library/amortized-time-complexity-in-data-structures"),
              tuple(
                  "resource-best-average-and-worst-case-analysis",
                  4,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Best, Average, and Worst-Case Analysis",
                  "https://www.geeksforgeeks.org/worst-average-and-best-case-analysis-of-algorithms/"),
              tuple(
                  "resource-prime-numbers",
                  5,
                  ContentRequirement.OPTIONAL,
                  "MANUAL",
                  "Prime Numbers",
                  "https://www.geeksforgeeks.org/prime-numbers/"));
      default ->
          throw new IllegalArgumentException("Unexpected structured-resource topic: " + topicKey);
    };
  }

  @Test
  void rejectsAContentReferenceThatDoesNotMatchTheTopic() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());
    TopicContentReference mismatchedReference =
        new TopicContentReference(
            "algorithms",
            "arrays-and-lists",
            "curriculum/algorithms/map/material.yaml",
            ARRAYS_CONTENT_SHA256);

    assertThatThrownBy(() -> repository.findContent(mismatchedReference))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("topic content reference mismatch");
  }

  @Test
  void rejectsAResourceWhoseChecksumDoesNotMatch() {
    ClasspathTopicContentRepository repository =
        repositoryWith(ClasspathTopicContentRepositoryTest.class.getClassLoader());
    TopicContentReference mismatchedReference =
        new TopicContentReference(
            "algorithms", "arrays-and-lists", ARRAYS_CONTENT_REFERENCE, "0".repeat(64));

    assertThatThrownBy(() -> repository.findContent(mismatchedReference))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("content checksum mismatch");
  }

  @Test
  void rejectsMarkdownPathsOutsideTheMaterialDirectory() {
    String manifest =
        """
        schemaVersion: 1
        id: material-array-list
        key: arrays-and-lists
        title: Arrays & Lists
        summary: Learn the trade-offs.
        articlePath: ../private.md
        quizPath: quiz.yaml
        outroPath: outro.md
        """;
    ClasspathTopicContentRepository repository =
        repositoryWith(Map.of(ARRAYS_CONTENT_REFERENCE, manifest));

    assertThatThrownBy(() -> repository.findContent(versionFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe Markdown path");
  }

  @Test
  void failsClosedWhenAReferencedArticleIsMissing() {
    String manifest =
        """
        schemaVersion: 1
        id: material-array-list
        key: arrays-and-lists
        title: Arrays & Lists
        summary: Learn the trade-offs.
        articlePath: article.md
        quizPath: quiz.yaml
        outroPath: outro.md
        items:
          - id: problem-example
            type: PROBLEM
            position: 1
            requirement: REQUIRED
            sourceGroup: Easy
            provider: LEETCODE
            title: Example
            url: https://leetcode.com/problems/example/
        resources: []
        """;
    String quiz =
        """
        schemaVersion: 1
        id: quiz-example
        title: Example quiz
        completionPolicy: MANUAL_REVIEW
        questions:
          - id: quiz-question
            type: REVEAL
            prompt: Example?
            answer: Example.
        """;
    ClasspathTopicContentRepository repository =
        repositoryWith(
            Map.of(
                ARRAYS_CONTENT_REFERENCE,
                manifest,
                "curriculum/algorithms/arrays-and-lists/quiz.yaml",
                quiz));

    assertThatThrownBy(() -> repository.findContent(versionFor(manifest)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(
            "Missing curriculum resource: " + "curriculum/algorithms/arrays-and-lists/article.md");
  }

  @Test
  void readsAReadingOnlyMaterialWithoutQuizOrOutro() {
    String manifest =
        """
        schemaVersion: 1
        id: material-array-list
        key: arrays-and-lists
        title: Arrays & Lists
        summary: Learn the trade-offs.
        articlePath: article.md
        items: []
        resources: []
        """;
    ClasspathTopicContentRepository repository =
        repositoryWith(
            Map.of(
                ARRAYS_CONTENT_REFERENCE,
                manifest,
                "curriculum/algorithms/arrays-and-lists/article.md",
                "## Article\n\nRead this material."));

    TopicContent result = repository.findContent(versionFor(manifest));

    assertThat(result.article().articleMarkdown()).isEqualTo("## Article\n\nRead this material.");
    assertThat(result.problems()).isEmpty();
    assertThat(result.quiz()).isNull();
    assertThat(result.outroMarkdown()).isNull();
    assertThat(result.resources()).isEmpty();
  }

  private TopicContentReference arraysContentReference() {
    return new TopicContentReference(
        "algorithms", "arrays-and-lists", ARRAYS_CONTENT_REFERENCE, ARRAYS_CONTENT_SHA256);
  }

  private TopicContentReference versionFor(String manifest) {
    return new TopicContentReference(
        "algorithms", "arrays-and-lists", ARRAYS_CONTENT_REFERENCE, sha256(manifest));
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
    return new ClasspathTopicContentRepository(
        reader, new CurriculumResourceValidator(), new TopicContentResourceMapper());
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
