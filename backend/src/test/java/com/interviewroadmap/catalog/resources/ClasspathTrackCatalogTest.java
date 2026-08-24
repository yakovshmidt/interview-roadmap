package com.interviewroadmap.catalog.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.interviewroadmap.catalog.application.Track;
import com.interviewroadmap.catalog.resources.validator.CurriculumResourceValidator;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClasspathTrackCatalogTest {

  @Test
  void readsTheAlgorithmsTrackFromClasspathResources() {
    ClasspathTrackCatalog catalog = catalogWith(ClasspathTrackCatalogTest.class.getClassLoader());

    List<Track> tracks = catalog.listTracks();

    assertThat(tracks)
        .singleElement()
        .satisfies(
            track -> {
              assertThat(track.slug()).isEqualTo("algorithms");
              assertThat(track.title()).isEqualTo("Algorithms");
              assertThat(track.topics())
                  .singleElement()
                  .satisfies(
                      topic -> {
                        assertThat(topic.slug()).isEqualTo("arrays-and-lists");
                        assertThat(topic.title()).isEqualTo("Arrays & Lists");
                        assertThat(topic.position()).isEqualTo(1);
                      });
            });
  }

  @Test
  void rejectsUnsupportedSchemaVersions() {
    ClasspathTrackCatalog catalog = catalogWithIndex("schemaVersion: 2\ntracks: []\n");

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("schema version");
  }

  @Test
  void rejectsUnsafeResourcePaths() {
    ClasspathTrackCatalog catalog =
        catalogWithIndex("schemaVersion: 1\ntracks:\n  - path: ../application.yaml\n");

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsUnsafeMaterialPathsBeforeReadingThem() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: ../application.yaml
                    position: 1
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("unsafe resource path");
  }

  @Test
  void rejectsTrackSlugThatDoesNotMatchItsIndexedDirectory() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: private
                title: Private track
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("track path mismatch");
  }

  @Test
  void rejectsIncompleteMaterialMetadata() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v1/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v1/material.yaml",
                """
                schemaVersion: 1
                version: 1
                slug: arrays-and-lists
                title: Arrays & Lists
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("blank text");
  }

  @Test
  void rejectsMaterialVersionThatDoesNotMatchItsPath() {
    ClasspathTrackCatalog catalog =
        catalogWith(
            Map.of(
                "curriculum/index.yaml",
                "schemaVersion: 1\ntracks:\n  - path: algorithms/track.yaml\n",
                "curriculum/algorithms/track.yaml",
                """
                schemaVersion: 1
                slug: algorithms
                title: Algorithms
                materials:
                  - slug: arrays-and-lists
                    path: arrays-and-lists/v2/material.yaml
                    position: 1
                """,
                "curriculum/algorithms/arrays-and-lists/v2/material.yaml",
                """
                schemaVersion: 1
                version: 1
                slug: arrays-and-lists
                title: Arrays & Lists
                summary: Learn the trade-offs.
                """));

    assertThatThrownBy(catalog::listTracks)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("material version path mismatch");
  }

  private ClasspathTrackCatalog catalogWithIndex(String indexYaml) {
    return catalogWith(Map.of("curriculum/index.yaml", indexYaml));
  }

  private ClasspathTrackCatalog catalogWith(Map<String, String> resources) {
    return catalogWith(classLoader(resources));
  }

  private ClasspathTrackCatalog catalogWith(ClassLoader classLoader) {
    ClasspathCurriculumReader reader =
        new ClasspathCurriculumReader(classLoader, new ObjectMapper(new YAMLFactory()));
    return new ClasspathTrackCatalog(reader, new CurriculumResourceValidator());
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
