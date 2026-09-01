package com.interviewroadmap.catalog.resources;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class CurriculumResourcesTest {

  private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

  @Test
  void includesTheReviewedAlgorithmsCurriculum() throws IOException {
    Map<String, Object> track = readYaml("curriculum/algorithms/track.yaml");
    Map<String, Object> foundation =
        readYaml("curriculum/algorithms/leetcode-problem-solving/v1/material.yaml");
    Map<String, Object> material =
        readYaml("curriculum/algorithms/arrays-and-lists/v1/material.yaml");
    Map<String, Object> quiz = readYaml("curriculum/algorithms/arrays-and-lists/v1/quiz.yaml");

    assertThat(track).containsEntry("schemaVersion", 1).containsEntry("key", "algorithms");
    List<Map<String, Object>> materials = maps(track.get("materials"));
    assertThat(materials).hasSize(15);
    assertThat(materials.getFirst())
        .containsEntry("key", "leetcode-problem-solving")
        .containsEntry("path", "leetcode-problem-solving/v1/material.yaml")
        .containsEntry("position", 1);
    assertThat(materials)
        .extracting(materialReference -> materialReference.get("key"))
        .contains(
            "strings",
            "time-complexity",
            "space-complexity",
            "coding-mocks",
            "stack-and-queue",
            "map")
        .contains(
            "heap-priority-queue",
            "trees",
            "graphs",
            "tries",
            "backtracking",
            "greedy",
            "dynamic-programming");
    String catalogueSeed = readText("db/migration/V2__seed_algorithms_resource_catalogue.sql");
    for (Map<String, Object> materialReference : materials) {
      String materialPath = "curriculum/algorithms/" + materialReference.get("path");
      String expectedSeedEntry =
          "'" + materialPath + "',\n      '" + sha256(readText(materialPath)) + "'";
      assertThat(catalogueSeed).contains(expectedSeedEntry);
    }
    List<String> importedArticleKeys =
        List.of(
            "time-complexity",
            "space-complexity",
            "coding-mocks",
            "stack-and-queue",
            "map",
            "heap-priority-queue",
            "trees",
            "graphs",
            "tries",
            "backtracking",
            "greedy",
            "dynamic-programming");
    Map<String, Integer> structuredProblemCounts =
        Map.of(
            "backtracking", 7,
            "graphs", 12,
            "greedy", 9,
            "heap-priority-queue", 13,
            "map", 13,
            "stack-and-queue", 29,
            "trees", 13,
            "tries", 7);
    Map<String, Integer> structuredResourceCounts = Map.of("graphs", 3, "time-complexity", 5);
    for (String key : importedArticleKeys) {
      Map<String, Object> importedMaterial =
          readYaml("curriculum/algorithms/" + key + "/v1/material.yaml");
      assertThat(importedMaterial)
          .containsEntry("key", key)
          .containsEntry("articlePath", "article.md");
      assertThat(readText("curriculum/algorithms/" + key + "/v1/article.md"))
          .doesNotContain("Coming soon")
          .hasSizeGreaterThan(500);

      Integer expectedProblemCount = structuredProblemCounts.get(key);
      if (expectedProblemCount != null) {
        List<Map<String, Object>> structuredProblems = maps(importedMaterial.get("items"));
        assertThat(structuredProblems).hasSize(expectedProblemCount);
        assertThat(structuredProblems)
            .extracting(problem -> problem.get("position"))
            .containsExactlyElementsOf(range(1, expectedProblemCount));
        assertThat(structuredProblems)
            .extracting(problem -> problem.get("type"))
            .containsOnly("PROBLEM");
        assertThat(structuredProblems)
            .extracting(problem -> problem.get("requirement"))
            .allMatch(Set.of("REQUIRED", "OPTIONAL")::contains);
        assertThat(readText("curriculum/algorithms/" + key + "/v1/article.md"))
            .doesNotContain("Practice Problems");
      }

      Integer expectedResourceCount = structuredResourceCounts.get(key);
      if (expectedResourceCount != null) {
        List<Map<String, Object>> structuredResources = maps(importedMaterial.get("resources"));
        assertThat(structuredResources).hasSize(expectedResourceCount);
        assertThat(structuredResources)
            .extracting(resource -> resource.get("id"))
            .doesNotHaveDuplicates();
        assertThat(structuredResources)
            .extracting(resource -> resource.get("position"))
            .containsExactlyElementsOf(range(1, expectedResourceCount));
        assertThat(structuredResources)
            .extracting(resource -> resource.get("type"))
            .containsOnly("LINK");
        assertThat(structuredResources)
            .extracting(resource -> resource.get("requirement"))
            .containsOnly("OPTIONAL");
        assertThat(structuredResources)
            .extracting(resource -> resource.get("completionPolicy"))
            .containsOnly("MANUAL");
        assertThat(readText("curriculum/algorithms/" + key + "/v1/article.md"))
            .doesNotContain("Extra Materials");
      }
    }
    assertThat(readText("curriculum/algorithms/strings/v1/article.md")).contains("## Coming soon");

    assertThat(foundation)
        .containsEntry("schemaVersion", 1)
        .containsEntry("version", 1)
        .containsEntry("id", "material-leetcode-problem-solving")
        .containsEntry("key", "leetcode-problem-solving")
        .containsEntry("articlePath", "article.md");
    assertThat(maps(foundation.get("items"))).isEmpty();
    assertThat(maps(foundation.get("resources"))).isEmpty();
    assertThat(foundation).doesNotContainKeys("quizPath", "outroPath");
    assertThat(readText("curriculum/algorithms/leetcode-problem-solving/v1/article.md"))
        .contains("## Problem-solving framework", "### Log mistakes", "## Wrapping up");

    assertThat(material)
        .containsEntry("schemaVersion", 1)
        .containsEntry("version", 1)
        .containsEntry("id", "material-array-list")
        .containsEntry("articlePath", "article.md")
        .containsEntry("quizPath", "quiz.yaml")
        .containsEntry("outroPath", "outro.md");
    List<Map<String, Object>> items = maps(material.get("items"));
    assertThat(items).hasSize(19);
    assertThat(items).extracting(item -> item.get("id")).doesNotHaveDuplicates();
    assertThat(items)
        .extracting(item -> item.get("position"))
        .containsExactlyElementsOf(range(1, 19));
    assertThat(items).extracting(item -> item.get("type")).containsOnly("PROBLEM");
    assertThat(items)
        .extracting(item -> item.get("requirement"))
        .allMatch(Set.of("REQUIRED", "OPTIONAL")::contains);
    List<Map<String, Object>> resources = maps(material.get("resources"));
    assertThat(resources).hasSize(4);
    assertThat(resources).extracting(resource -> resource.get("id")).doesNotHaveDuplicates();
    assertThat(resources)
        .extracting(resource -> resource.get("position"))
        .containsExactlyElementsOf(range(1, 4));
    assertThat(resources).extracting(resource -> resource.get("type")).containsOnly("LINK");
    assertThat(resources)
        .extracting(resource -> resource.get("requirement"))
        .containsOnly("OPTIONAL");
    assertThat(resources)
        .extracting(resource -> resource.get("completionPolicy"))
        .containsOnly("MANUAL");

    assertThat(readText("curriculum/algorithms/arrays-and-lists/v1/article.md"))
        .contains("## Arrays", "## What is a list?", "## Common interview traps");
    assertThat(readText("curriculum/algorithms/arrays-and-lists/v1/outro.md"))
        .contains("## Wrapping up");

    assertThat(quiz)
        .containsEntry("schemaVersion", 1)
        .containsEntry("id", "quiz-arrays-and-lists")
        .containsEntry("completionPolicy", "MANUAL_REVIEW");
    List<Map<String, Object>> questions = maps(quiz.get("questions"));
    assertThat(questions).hasSize(4);
    assertThat(questions).extracting(question -> question.get("id")).doesNotHaveDuplicates();
    assertThat(questions).extracting(question -> question.get("type")).containsOnly("REVEAL");
  }

  private Map<String, Object> readYaml(String path) throws IOException {
    try (InputStream stream = resource(path).getInputStream()) {
      return yamlMapper.readValue(stream, new TypeReference<>() {});
    }
  }

  private String readText(String path) throws IOException {
    return resource(path).getContentAsString(StandardCharsets.UTF_8);
  }

  @SuppressWarnings("unchecked")
  private List<Map<String, Object>> maps(Object value) {
    return (List<Map<String, Object>>) value;
  }

  private List<Integer> range(int first, int last) {
    return IntStream.rangeClosed(first, last).boxed().toList();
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

  private ClassPathResource resource(String path) {
    ClassPathResource resource = new ClassPathResource(path);

    assertThat(resource.exists()).isTrue();
    return resource;
  }
}
