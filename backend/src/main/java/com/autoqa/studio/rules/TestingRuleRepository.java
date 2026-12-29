package com.autoqa.studio.rules;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestingRuleRepository extends JpaRepository<TestingRuleEntity, String> {
    List<TestingRuleEntity> findByTenantIdOrderByScopeLevelAscPriorityAsc(String tenantId);
    List<TestingRuleEntity> findByTenantIdAndScopeLevelAndScopeIdOrderByPriorityAsc(
            String tenantId, String scopeLevel, String scopeId
    );
    Optional<TestingRuleEntity> findByTenantIdAndScopeLevelAndScopeIdAndRuleKey(
            String tenantId, String scopeLevel, String scopeId, String ruleKey
    );
    Optional<TestingRuleEntity> findByIdAndTenantId(String id, String tenantId);
}
