package com.interviewroadmap.identity.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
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
      List.of("/api/v1/admin/users/{userId}/track-grants")
          .forEach(
              path -> openApi.getPaths().get(path).getPost().setSecurity(List.of(sessionAndCsrf)));
      openApi
          .getPaths()
          .get("/api/v1/admin/users/{userId}/track-grants/{trackKey}")
          .getDelete()
          .setSecurity(List.of(sessionAndCsrf));
    };
  }

  @Bean
  OpenApiCustomizer localLoginCustomizer() {
    return openApi -> {
      SecurityRequirement csrf = new SecurityRequirement().addList("csrfToken");
      ObjectSchema form = new ObjectSchema();
      form.addProperty("identifier", new StringSchema());
      form.addProperty("password", new StringSchema().format("password"));
      form.addProperty("remember-me", new StringSchema()._default("false"));
      form.setRequired(List.of("identifier", "password"));
      Operation operation =
          new Operation()
              .operationId("loginWithCredentials")
              .summary("Start a server-side session with local credentials")
              .security(List.of(csrf))
              .requestBody(
                  new RequestBody()
                      .required(true)
                      .content(
                          new Content()
                              .addMediaType(
                                  "application/x-www-form-urlencoded",
                                  new MediaType().schema(form))))
              .responses(
                  new ApiResponses()
                      .addApiResponse("204", new ApiResponse().description("Session created"))
                      .addApiResponse("401", new ApiResponse().description("Credentials rejected"))
                      .addApiResponse("403", new ApiResponse().description("CSRF token rejected"))
                      .addApiResponse("411", new ApiResponse().description("Length required"))
                      .addApiResponse("413", new ApiResponse().description("Request too large"))
                      .addApiResponse("429", new ApiResponse().description("Too many attempts")));
      openApi.getPaths().addPathItem("/api/v1/auth/login", new PathItem().post(operation));
    };
  }
}
