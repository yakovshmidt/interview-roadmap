package com.interviewroadmap.catalog.repository.classpath;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class ClasspathCurriculumReader {

  private final ClassLoader classLoader;
  private final ObjectMapper yamlMapper;

  ClasspathCurriculumReader(ClassLoader classLoader, ObjectMapper yamlMapper) {
    this.classLoader = classLoader;
    this.yamlMapper = yamlMapper;
  }

  <T> T readYaml(String path, TypeReference<T> type) {
    return readYaml(readBytes(path), path, type);
  }

  <T> T readYaml(byte[] content, String path, TypeReference<T> type) {
    try {
      return yamlMapper.readValue(content, type);
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read curriculum resource: " + path, exception);
    }
  }

  byte[] readBytes(String path) {
    try (InputStream stream = classLoader.getResourceAsStream(path)) {
      if (stream == null) {
        throw new IllegalStateException("Missing curriculum resource: " + path);
      }
      return stream.readAllBytes();
    } catch (IOException exception) {
      throw new IllegalStateException("Cannot read curriculum resource: " + path, exception);
    }
  }

  String readText(String path) {
    String content = new String(readBytes(path), StandardCharsets.UTF_8);
    if (content.isBlank()) {
      throw new IllegalStateException("Blank curriculum resource: " + path);
    }
    return content;
  }

  String sha256(byte[] content) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable", exception);
    }
  }
}
