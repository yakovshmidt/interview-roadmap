import org.gradle.jvm.toolchain.JvmVendorSpec

plugins {
  java
  id("org.springframework.boot")
  id("com.diffplug.spotless")
}

val javaVersion = providers.gradleProperty("javaVersion").map(String::toInt).get()
val springBootVersion = providers.gradleProperty("springBootVersion").get()
val springdocVersion = providers.gradleProperty("springdocVersion").get()
val googleJavaFormatVersion = providers.gradleProperty("googleJavaFormatVersion").get()
val testcontainersVersion = providers.gradleProperty("testcontainersVersion").get()

group = "com.interviewroadmap"
version = "0.0.1-SNAPSHOT"

java {
  toolchain {
    languageVersion = JavaLanguageVersion.of(javaVersion)
    vendor = JvmVendorSpec.ADOPTIUM
  }
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("org.springframework.boot:spring-boot-dependencies:$springBootVersion"))
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("org.springframework.boot:spring-boot-starter-flyway")
  implementation("org.springframework.boot:spring-boot-starter-data-jpa")
  implementation("org.springframework.boot:spring-boot-starter-oauth2-client")
  implementation("org.springframework.boot:spring-boot-starter-session-jdbc")
  implementation("org.springframework.boot:spring-boot-starter-validation")
  implementation("org.springframework.boot:spring-boot-starter-web")
  implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springdocVersion")
  implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml")
  implementation("org.flywaydb:flyway-database-postgresql")

  compileOnly("org.jspecify:jspecify")

  runtimeOnly("org.postgresql:postgresql")

  testImplementation(platform("org.testcontainers:testcontainers-bom:$testcontainersVersion"))
  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testImplementation("org.springframework.boot:spring-boot-testcontainers")
  testImplementation("org.springframework.security:spring-security-test")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
  testImplementation("org.testcontainers:testcontainers-postgresql")
}

spotless {
  java {
    googleJavaFormat(googleJavaFormatVersion)
  }
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
  systemProperty("spring.session.jdbc.cleanup-cron", "-")
}
