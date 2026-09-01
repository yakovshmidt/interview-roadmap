FROM eclipse-temurin:26-jdk@sha256:c0fe66ea21e972724000cf402f8081c7841d960839f69cb0754f40b40f74b2cc AS build

WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:26-jdk@sha256:c0fe66ea21e972724000cf402f8081c7841d960839f69cb0754f40b40f74b2cc

RUN apt-get update \
    && apt-get install --no-install-recommends --yes curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system roadmap \
    && useradd --system --gid roadmap --no-create-home roadmap
WORKDIR /app
COPY --from=build --chown=roadmap:roadmap /workspace/build/libs/interview-roadmap-backend-*.jar app.jar

USER roadmap
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
