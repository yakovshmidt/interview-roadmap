package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface ExternalIdentityRepository extends Repository<ExternalIdentityEntity, UUID> {

  Optional<ExternalIdentityEntity> findByProviderAndIssuerAndSubject(
      ExternalIdentityProvider provider, String issuer, String subject);

  ExternalIdentityEntity save(ExternalIdentityEntity identity);
}
