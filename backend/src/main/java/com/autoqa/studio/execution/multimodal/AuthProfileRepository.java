package com.autoqa.studio.execution.multimodal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuthProfileRepository extends JpaRepository<AuthProfileEntity, String> {
    List<AuthProfileEntity> findByProjectIdAndTenantIdOrderByNameAsc(String projectId, String tenantId);
}
