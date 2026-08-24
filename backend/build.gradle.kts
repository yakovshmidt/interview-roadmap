import org.gradle.jvm.toolchain.JvmVendorSpec

plugins {
  java
  id("org.springframework.boot") version "4.1.1"
  id("com.diffplug.spotless") version "7.2.1"
}

group = "com.interviewroadmap"
version = "0.0.1-SNAPSHOT"

java {
  toolchain {
    languageVersion = JavaLanguageVersion.of(25)
    vendor = JvmVendorSpec.ADOPTIUM
  }
}

repositories {
  mavenCentral()
}

dependencies {
  implementation(platform("org.springframework.boot:spring-boot-dependencies:4.1.1"))
  implementation("org.springframework.boot:spring-boot-starter-actuator")
  implementation("org.springframework.boot:spring-boot-starter-web")

  testImplementation("org.springframework.boot:spring-boot-starter-test")
}

spotless {
  java {
    googleJavaFormat("1.28.0")
  }
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
}
