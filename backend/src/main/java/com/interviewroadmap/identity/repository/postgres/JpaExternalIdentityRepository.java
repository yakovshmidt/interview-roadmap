package com.interviewroadmap.identity.repository.postgres;

import com.interviewroadmap.identity.model.entity.ExternalIdentityEntity;
import com.interviewroadmap.identity.model.entity.ExternalIdentityProvider;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

interface JpaExternalIdentityRepository extends Repository<ExternalIdentityEntity, UUID> {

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

  @Query(
      value = "select pg_advisory_xact_lock(hashtextextended(:identityKey, 0))",
      nativeQuery = true)
  void lock(@Param("identityKey") String identityKey);

  ExternalIdentityEntity save(ExternalIdentityEntity identity);
}
