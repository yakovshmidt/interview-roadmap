package com.interviewroadmap.roadmap.config;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("local & !production")
class RoadmapOpenApiConfiguration {

  @Bean
  OpenApiCustomizer roadmapMutationSecurityCustomizer() {
    return openApi -> {
      SecurityRequirement sessionAndCsrf =
          new SecurityRequirement().addList("sessionCookie").addList("csrfToken");
      List<Operation> mutations =
          List.of(
              openApi.getPaths().get("/api/v1/admin/users/{userId}/roadmap").getPut(),
              openApi.getPaths().get("/api/v1/admin/roadmap-templates").getPost(),
              openApi.getPaths().get("/api/v1/admin/roadmap-templates/{templateId}").getPut(),
              openApi.getPaths().get("/api/v1/admin/roadmap-templates/{templateId}").getDelete(),
              openApi.getPaths().get("/api/v1/admin/users/{userId}/roadmap-template").getPost());
      mutations.forEach(operation -> operation.setSecurity(List.of(sessionAndCsrf)));
    };
  }
}
