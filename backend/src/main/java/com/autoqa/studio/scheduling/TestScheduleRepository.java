package com.autoqa.studio.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestScheduleRepository extends JpaRepository<TestScheduleEntity, String> {
    List<TestScheduleEntity> findByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
    Optional<TestScheduleEntity> findByIdAndTenantId(String id, String tenantId);
}
