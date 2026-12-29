package com.autoqa.studio.healing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LocatorHealingEventRepository extends JpaRepository<LocatorHealingEventEntity, String> {
    List<LocatorHealingEventEntity> findByProjectIdAndTenantIdOrderByCreatedAtDesc(String projectId, String tenantId);
    List<LocatorHealingEventEntity> findByProjectIdAndTenantIdAndApprovalStatusOrderByCreatedAtDesc(
            String projectId, String tenantId, String approvalStatus
    );
    Optional<LocatorHealingEventEntity> findByIdAndTenantId(String id, String tenantId);
}
