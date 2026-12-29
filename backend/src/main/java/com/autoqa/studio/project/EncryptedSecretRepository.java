package com.autoqa.studio.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EncryptedSecretRepository extends JpaRepository<EncryptedSecretEntity, String> {
    List<EncryptedSecretEntity> findByProjectIdAndTenantIdOrderBySecretKeyAsc(String projectId, String tenantId);
    Optional<EncryptedSecretEntity> findByProjectIdAndEnvironmentIdAndSecretKeyAndTenantId(
            String projectId, String environmentId, String secretKey, String tenantId
    );
    Optional<EncryptedSecretEntity> findByIdAndProjectIdAndTenantId(String id, String projectId, String tenantId);
}
