package com.autoqa.studio.authoring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestDatasetRepository extends JpaRepository<TestDatasetEntity, String> {
    List<TestDatasetEntity> findByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
}
