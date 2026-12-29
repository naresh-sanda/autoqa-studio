package com.autoqa.studio.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppSettingRepository extends JpaRepository<AppSettingEntity, AppSettingId> {
    List<AppSettingEntity> findByTenantId(String tenantId);
}
