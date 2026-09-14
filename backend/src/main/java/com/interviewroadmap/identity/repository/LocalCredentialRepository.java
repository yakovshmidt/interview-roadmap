package com.interviewroadmap.identity.repository;

import com.interviewroadmap.identity.model.entity.LocalCredentialEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface LocalCredentialRepository extends Repository<LocalCredentialEntity, UUID> {

  boolean existsByUsername(String username);

  Optional<LocalCredentialEntity> findByUsername(String username);

  Optional<LocalCredentialEntity> findByUserId(UUID userId);

  LocalCredentialEntity save(LocalCredentialEntity credential);
}
