import org.gradle.jvm.toolchain.JvmVendorSpec

plugins {
  java
  id("org.springframework.boot")
  id("com.diffplug.spotless")
}

val javaVersion = providers.gradleProperty("javaVersion").map(String::toInt).get()
val springBootVersion = providers.gradleProperty("springBootVersion").get()
val googleJavaFormatVersion = providers.gradleProperty("googleJavaFormatVersion").get()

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
  implementation("org.springframework.boot:spring-boot-starter-web")

  testImplementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml")
  testImplementation("org.springframework.boot:spring-boot-starter-test")
}

spotless {
  java {
    googleJavaFormat(googleJavaFormatVersion)
  }
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
}
