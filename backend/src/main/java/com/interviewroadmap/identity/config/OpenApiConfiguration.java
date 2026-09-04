package com.interviewroadmap.identity.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("local & !production")
class OpenApiConfiguration {

  @Bean
  OpenAPI interviewRoadmapOpenApi() {
    return new OpenAPI()
        .info(new Info().title("Interview Roadmap API").version("0.1.0"))
        .components(
            new Components()
                .addSecuritySchemes(
                    "sessionCookie",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("SESSION"))
                .addSecuritySchemes(
                    "csrfToken",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name("X-CSRF-TOKEN")));
  }

  @Bean
  OpenApiCustomizer adminMutationSecurityCustomizer() {
    return openApi -> {
      SecurityRequirement sessionAndCsrf =
          new SecurityRequirement().addList("sessionCookie").addList("csrfToken");
      List.of(
              "/api/v1/admin/users/{userId}/approve",
              "/api/v1/admin/users/{userId}/reject",
              "/api/v1/admin/users/{userId}/track-grants")
          .forEach(
              path -> openApi.getPaths().get(path).getPost().setSecurity(List.of(sessionAndCsrf)));
      openApi
          .getPaths()
          .get("/api/v1/admin/users/{userId}/track-grants/{trackKey}")
          .getDelete()
          .setSecurity(List.of(sessionAndCsrf));
    };
  }
}
