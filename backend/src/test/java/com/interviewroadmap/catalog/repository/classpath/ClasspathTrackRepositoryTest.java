package com.interviewroadmap.catalog.repository.classpath;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.model.entity.Track;
import com.interviewroadmap.catalog.validator.CurriculumResourceValidator;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClasspathTrackRepositoryTest {

  @Test
  void readsTheAlgorithmsTrackFromClasspathResources() {
    ClasspathTrackRepository repository =
        repositoryWith(ClasspathTrackRepositoryTest.class.getClassLoader());

    List<Track> tracks = repository.listTracks();

    assertThat(tracks)
        .singleElement()
        .satisfies(
            track -> {
              assertThat(track.key()).isEqualTo("algorithms");
              assertThat(track.title()).isEqualTo("Algorithms");
              assertThat(track.topics())
                  .extracting(topic -> topic.key(), topic -> topic.position())
                  .containsExactly(
                      org.assertj.core.groups.Tuple.tuple("leetcode-problem-solving", 1),
                      org.assertj.core.groups.Tuple.tuple("time-complexity", 2),
                      org.assertj.core.groups.Tuple.tuple("space-complexity", 3),
                      org.assertj.core.groups.Tuple.tuple("coding-mocks", 4),
                      org.assertj.core.groups.Tuple.tuple("arrays-and-lists", 5),
                      org.assertj.core.groups.Tuple.tuple("map", 6),
                      org.assertj.core.groups.Tuple.tuple("stack-and-queue", 7),
                      org.assertj.core.groups.Tuple.tuple("heap-priority-queue", 8),
                      org.assertj.core.groups.Tuple.tuple("trees", 9),
                      org.assertj.core.groups.Tuple.tuple("graphs", 10),
                      org.assertj.core.groups.Tuple.tuple("tries", 11),
                      org.assertj.core.groups.Tuple.tuple("strings", 12),
                      org.assertj.core.groups.Tuple.tuple("backtracking", 13),
                      org.assertj.core.groups.Tuple.tuple("greedy", 14),
                      org.assertj.core.groups.Tuple.tuple("dynamic-programming", 15));
            });
  }

  @Test
  void rejectsUnsupportedSchemaVersions() {
    ClasspathTrackRepository repository = repositoryWithIndex("schemaVersion: 2\ntracks: []\n");

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("schema version");
  }

  @Test
  void rejectsUnsafeResourcePaths() {
    ClasspathTrackRepository repository =
        repositoryWithIndex("schemaVersion: 1\ntracks:\n  - path: ../application.yaml\n");

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsUnsafeMaterialPathsBeforeReadingThem() {
    ClasspathTrackRepository repository =
        repositoryWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                key: algorithms
                title: Algorithms
                materials:
                  - key: arrays-and-lists
                    path: ../application.yaml
                    position: 1
                """));

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsTrackKeyThatDoesNotMatchItsIndexedDirectory() {
    ClasspathTrackRepository repository =
        repositoryWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                key: private
                title: Private track
                materials:
                  - key: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """));

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("track path mismatch");
  }

  @Test
  void rejectsIncompleteMaterialMetadata() {
    ClasspathTrackRepository repository =
        repositoryWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                key: algorithms
                title: Algorithms
                materials:
                  - key: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v1/material.yaml",
                """
                schemaVersion: 1
                version: 1
                key: arrays-and-lists
                title: Arrays & Lists
                """));

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("blank text");
  }

  @Test
  void rejectsMaterialVersionThatDoesNotMatchItsPath() {
    ClasspathTrackRepository repository =
        repositoryWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                key: algorithms
                title: Algorithms
                materials:
                  - key: arrays-and-lists
                    path: arrays-and-lists/v2/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v2/material.yaml",
                """
                schemaVersion: 1
                version: 1
                key: arrays-and-lists
                title: Arrays & Lists
                summary: Learn the trade-offs.
                """));

    assertThatThrownBy(repository::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("material version path mismatch");
  }

  private ClasspathTrackRepository repositoryWithIndex(String indexYaml) {
    return repositoryWith(Map.of("curriculum/index.yaml", indexYaml));
  }

  private ClasspathTrackRepository repositoryWith(Map<String, String> resources) {
    return repositoryWith(classLoader(resources));
  }

  private ClasspathTrackRepository repositoryWith(ClassLoader classLoader) {
    ClasspathCurriculumReader reader =
        new ClasspathCurriculumReader(classLoader, new ObjectMapper(new YAMLFactory()));
    return new ClasspathTrackRepository(reader, new CurriculumResourceValidator());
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
