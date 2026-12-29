package com.autoqa.studio.execution.orchestrator;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestRunRepository extends JpaRepository<TestRunEntity, String> {
    List<TestRunEntity> findByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
    Optional<TestRunEntity> findByIdAndTenantId(String id, String tenantId);
}
