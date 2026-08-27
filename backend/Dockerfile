FROM eclipse-temurin:25-jdk-alpine@sha256:09349d79941fd53bb3d487b393ca118d8853c08c09193f416fe6a8718df9e732 AS build

WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:25-jre-alpine@sha256:3137541deb3cac6626b5d9a4a2187bc0d6a34312f858bd2c67dd01e732e6b682

RUN addgroup -S roadmap && adduser -S roadmap -G roadmap
WORKDIR /app
COPY --from=build --chown=roadmap:roadmap /workspace/build/libs/interview-roadmap-backend-*.jar app.jar

USER roadmap
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
