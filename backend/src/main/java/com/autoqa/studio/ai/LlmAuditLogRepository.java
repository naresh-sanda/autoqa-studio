package com.autoqa.studio.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LlmAuditLogRepository extends JpaRepository<LlmAuditLogEntity, String> {
    List<LlmAuditLogEntity> findTop100ByTenantIdOrderByCreatedAtDesc(String tenantId);
}
