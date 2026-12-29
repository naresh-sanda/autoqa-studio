package com.autoqa.studio.authoring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCaseEntity, String> {
    List<TestCaseEntity> findBySuiteIdAndTenantIdOrderByCreatedAtDesc(String suiteId, String tenantId);
    Optional<TestCaseEntity> findByIdAndTenantId(String id, String tenantId);
}
