package com.autoqa.studio.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<ProjectEntity, String> {
    List<ProjectEntity> findByTenantIdOrderByCreatedAtDesc(String tenantId);
    Optional<ProjectEntity> findByIdAndTenantId(String id, String tenantId);
}
