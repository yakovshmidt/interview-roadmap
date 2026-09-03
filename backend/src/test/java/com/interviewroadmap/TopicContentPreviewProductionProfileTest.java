package com.interviewroadmap;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@ActiveProfiles({"local", "production"})
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class TopicContentPreviewProductionProfileTest {

  private final URI previewEndpoint;
  private final URI openApiEndpoint;

  @Container @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.6-alpine");

  TopicContentPreviewProductionProfileTest(@LocalServerPort int port) {
    this.previewEndpoint =
        URI.create(
            "http://localhost:"
                + port
                + "/api/v1/preview/tracks/algorithms/topics/arrays-and-lists/versions/1");
    this.openApiEndpoint = URI.create("http://localhost:" + port + "/v3/api-docs");
  }

  @Test
  void doesNotExposeThePreviewRouteWhenTheProductionProfileIsAlsoActive()
      throws IOException, InterruptedException {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(previewEndpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(404);
  }

  @Test
  void doesNotExposeOpenApiWhenTheProductionProfileIsActive()
      throws IOException, InterruptedException {
    HttpResponse<String> response =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(openApiEndpoint).GET().build(),
                HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(404);
  }
}
