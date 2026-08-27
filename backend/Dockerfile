FROM container-registry.oracle.com/java/openjdk:25-oraclelinux9@sha256:f0135b6c0680a00b9903c35444d0aa44a18136bcf90450ed3d1313f7e7b73a2c AS build

WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon bootJar

FROM container-registry.oracle.com/java/openjdk:25-oraclelinux9@sha256:f0135b6c0680a00b9903c35444d0aa44a18136bcf90450ed3d1313f7e7b73a2c

RUN groupadd --system roadmap && useradd --system --gid roadmap --no-create-home roadmap
WORKDIR /app
COPY --from=build --chown=roadmap:roadmap /workspace/build/libs/interview-roadmap-backend-*.jar app.jar

USER roadmap
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
