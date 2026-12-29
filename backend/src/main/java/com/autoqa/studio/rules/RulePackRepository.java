package com.autoqa.studio.rules;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RulePackRepository extends JpaRepository<RulePackEntity, String> {
    List<RulePackEntity> findBySystemPackTrueOrTenantIdOrderByNameAsc(String tenantId);
    Optional<RulePackEntity> findByCode(String code);
}
