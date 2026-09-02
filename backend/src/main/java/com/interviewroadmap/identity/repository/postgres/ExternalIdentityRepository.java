package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface ExternalIdentityRepository extends Repository<ExternalIdentityEntity, UUID> {

  @Query(
      """
      select identity
      from ExternalIdentityEntity identity
      join fetch identity.user
      where identity.provider = :provider
        and identity.issuer = :issuer
        and identity.subject = :subject
      """)
  Optional<ExternalIdentityEntity> find(
      @Param("provider") ExternalIdentityProvider provider,
      @Param("issuer") String issuer,
      @Param("subject") String subject);

  ExternalIdentityEntity save(ExternalIdentityEntity identity);
}
