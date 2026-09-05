package com.interviewroadmap.progress.config;

import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("local & !production")
class ProgressOpenApiConfiguration {

  private static final String CHECKPOINT_PATH =
      "/api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/checkpoints/{checkpointKey}";
  private static final String TOPIC_COMPLETION_PATH =
      "/api/v1/learn/tracks/{trackKey}/topics/{topicKey}/progress/completion";

  @Bean
  OpenApiCustomizer progressMutationSecurityCustomizer() {
    return openApi -> {
      SecurityRequirement sessionAndCsrf =
          new SecurityRequirement().addList("sessionCookie").addList("csrfToken");
      openApi.getPaths().get(CHECKPOINT_PATH).getPut().setSecurity(List.of(sessionAndCsrf));
      openApi.getPaths().get(CHECKPOINT_PATH).getDelete().setSecurity(List.of(sessionAndCsrf));
      openApi.getPaths().get(TOPIC_COMPLETION_PATH).getPut().setSecurity(List.of(sessionAndCsrf));
      openApi
          .getPaths()
          .get(TOPIC_COMPLETION_PATH)
          .getDelete()
          .setSecurity(List.of(sessionAndCsrf));
    };
  }
}
