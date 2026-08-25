package com.interviewroadmap.catalog.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "learning_module_revision")
public class TopicContentVersionEntity {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "module_id", nullable = false)
  private LearningTopicEntity topic;

  @Column(name = "revision_number", nullable = false)
  private int versionNumber;

  @Column(name = "resource_path", nullable = false)
  private String contentReference;

  @Column(name = "resource_sha256", nullable = false)
  private String contentSha256;

  protected TopicContentVersionEntity() {}
}
