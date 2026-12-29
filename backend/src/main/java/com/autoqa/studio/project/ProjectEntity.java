package com.autoqa.studio.project;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "projects")
public class ProjectEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 36, nullable = false)
    private String tenantId;

    @Column(length = 150, nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "global_rules", columnDefinition = "TEXT")
    private String globalRules;

    @Column(name = "app_type", length = 32, nullable = false)
    private String appType = "WEB_SAAS";

    @Column(name = "auto_heal_enabled", nullable = false)
    private boolean autoHealEnabled = true;

    @Column(name = "auto_promote_threshold", precision = 3, scale = 2, nullable = false)
    private BigDecimal autoPromoteThreshold = new BigDecimal("0.90");

    @Column(name = "default_browser", length = 32, nullable = false)
    private String defaultBrowser = "CHROMIUM";

    @Column(name = "default_timeout_ms", nullable = false)
    private int defaultTimeoutMs = 15000;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getGlobalRules() { return globalRules; }
    public void setGlobalRules(String globalRules) { this.globalRules = globalRules; }
    public String getAppType() { return appType; }
    public void setAppType(String appType) { this.appType = appType; }
    public boolean isAutoHealEnabled() { return autoHealEnabled; }
    public void setAutoHealEnabled(boolean autoHealEnabled) { this.autoHealEnabled = autoHealEnabled; }
    public BigDecimal getAutoPromoteThreshold() { return autoPromoteThreshold; }
    public void setAutoPromoteThreshold(BigDecimal autoPromoteThreshold) { this.autoPromoteThreshold = autoPromoteThreshold; }
    public String getDefaultBrowser() { return defaultBrowser; }
    public void setDefaultBrowser(String defaultBrowser) { this.defaultBrowser = defaultBrowser; }
    public int getDefaultTimeoutMs() { return defaultTimeoutMs; }
    public void setDefaultTimeoutMs(int defaultTimeoutMs) { this.defaultTimeoutMs = defaultTimeoutMs; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
