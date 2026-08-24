import org.gradle.jvm.toolchain.JvmVendorSpec
import org.jooq.meta.jaxb.Logging

plugins {
  java
  id("org.springframework.boot")
  id("com.diffplug.spotless")
  id("org.jooq.jooq-codegen-gradle")
}

val javaVersion = providers.gradleProperty("javaVersion").map(String::toInt).get()
val springBootVersion = providers.gradleProperty("springBootVersion").get()
val googleJavaFormatVersion = providers.gradleProperty("googleJavaFormatVersion").get()
val testcontainersVersion = providers.gradleProperty("testcontainersVersion").get()
val jooqVersion = providers.gradleProperty("jooqVersion").get()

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
  implementation("org.springframework.boot:spring-boot-starter-jooq")
  implementation("org.springframework.boot:spring-boot-starter-web")
  implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml")
  implementation("org.flywaydb:flyway-database-postgresql")

  jooqCodegen("org.jooq:jooq-meta-extensions:$jooqVersion")

  runtimeOnly("org.postgresql:postgresql")

  testImplementation(platform("org.testcontainers:testcontainers-bom:$testcontainersVersion"))
  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testImplementation("org.springframework.boot:spring-boot-testcontainers")
  testImplementation("org.testcontainers:testcontainers-junit-jupiter")
  testImplementation("org.testcontainers:testcontainers-postgresql")
}

spotless {
  java {
    googleJavaFormat(googleJavaFormatVersion)
    targetExclude("build/generated-src/jooq/**")
  }
}

jooq {
  configuration {
    logging = Logging.WARN
    generator {
      database {
        name = "org.jooq.meta.extensions.ddl.DDLDatabase"
        includes = "learning_track|learning_module|learning_module_revision"
        properties {
          property {
            key = "scripts"
            value = "src/main/resources/db/migration/*.sql"
          }
          property {
            key = "sort"
            value = "flyway"
          }
          property {
            key = "dialect"
            value = "POSTGRES"
          }
          property {
            key = "defaultNameCase"
            value = "lower"
          }
        }
      }
      generate {
        isDeprecated = false
        isPojos = false
      }
      target {
        packageName = "com.interviewroadmap.jooq"
        directory = "build/generated-src/jooq/main"
      }
    }
  }
}

tasks.named("compileJava") {
  dependsOn(tasks.named("jooqCodegen"))
}

tasks.withType<Test>().configureEach {
  useJUnitPlatform()
}
