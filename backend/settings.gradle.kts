pluginManagement {
  plugins {
    id("org.springframework.boot").version(providers.gradleProperty("springBootVersion"))
    id("com.diffplug.spotless").version(providers.gradleProperty("spotlessVersion"))
    id("org.jooq.jooq-codegen-gradle").version(providers.gradleProperty("jooqVersion"))
  }
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention")
      .version(providers.gradleProperty("foojayResolverVersion"))
}

rootProject.name = "interview-roadmap-backend"
