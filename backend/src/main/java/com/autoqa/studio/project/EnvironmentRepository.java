package com.autoqa.studio.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, String> {
    List<EnvironmentEntity> findByProjectIdOrderByNameAsc(String projectId);
    Optional<EnvironmentEntity> findByIdAndProjectId(String id, String projectId);
}
