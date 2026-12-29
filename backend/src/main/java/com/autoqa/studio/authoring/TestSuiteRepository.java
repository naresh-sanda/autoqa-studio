package com.autoqa.studio.authoring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestSuiteRepository extends JpaRepository<TestSuiteEntity, String> {
    List<TestSuiteEntity> findByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
    Optional<TestSuiteEntity> findByIdAndTenantId(String id, String tenantId);
}
