package com.autoqa.studio.authoring;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "test_cases")
public class TestCaseEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 36, nullable = false)
    private String tenantId;

    @Column(name = "suite_id", length = 36, nullable = false)
    private String suiteId;

    @Column(length = 255, nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "natural_lang_prompt", columnDefinition = "TEXT")
    private String naturalLangPrompt;

    @Column(name = "input_payload_json", columnDefinition = "JSON")
    private String inputPayloadJson;

    @Column(name = "cached_action_plan_json", columnDefinition = "JSON")
    private String cachedActionPlanJson;

    @Column(name = "plan_cache_hash", length = 64)
    private String planCacheHash;

    @Column(name = "test_type", length = 32, nullable = false)
    private String testType = "UI";

    @Column(length = 16, nullable = false)
    private String priority = "MEDIUM";

    @Column(length = 24, nullable = false)
    private String status = "ACTIVE";

    @Column(name = "tags_json", columnDefinition = "JSON")
    private String tagsJson;

    @Column(nullable = false)
    private int version = 1;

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
    public String getSuiteId() { return suiteId; }
    public void setSuiteId(String suiteId) { this.suiteId = suiteId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getNaturalLangPrompt() { return naturalLangPrompt; }
    public void setNaturalLangPrompt(String naturalLangPrompt) { this.naturalLangPrompt = naturalLangPrompt; }
    public String getInputPayloadJson() { return inputPayloadJson; }
    public void setInputPayloadJson(String inputPayloadJson) { this.inputPayloadJson = inputPayloadJson; }
    public String getCachedActionPlanJson() { return cachedActionPlanJson; }
    public void setCachedActionPlanJson(String cachedActionPlanJson) { this.cachedActionPlanJson = cachedActionPlanJson; }
    public String getPlanCacheHash() { return planCacheHash; }
    public void setPlanCacheHash(String planCacheHash) { this.planCacheHash = planCacheHash; }
    public String getTestType() { return testType; }
    public void setTestType(String testType) { this.testType = testType; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
