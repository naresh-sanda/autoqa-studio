package com.autoqa.studio.healing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locator_healing_events")
public class LocatorHealingEventEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 36, nullable = false)
    private String tenantId;

    @Column(name = "project_id", length = 36, nullable = false)
    private String projectId;

    @Column(name = "test_step_id", length = 36, nullable = false)
    private String testStepId;

    @Column(name = "run_result_id", length = 36, nullable = false)
    private String runResultId;

    @Column(name = "old_strategy", length = 32)
    private String oldStrategy;

    @Column(name = "old_locator", length = 500, nullable = false)
    private String oldLocator;

    @Column(name = "new_strategy", length = 32, nullable = false)
    private String newStrategy;

    @Column(name = "new_locator", length = 500, nullable = false)
    private String newLocator;

    @Column(name = "confidence_score", precision = 4, scale = 3, nullable = false)
    private BigDecimal confidenceScore;

    @Column(name = "ai_reasoning", columnDefinition = "TEXT", nullable = false)
    private String aiReasoning;

    @Column(name = "retry_succeeded", nullable = false)
    private boolean retrySucceeded;

    @Column(name = "approval_status", length = 24, nullable = false)
    private String approvalStatus = "PENDING_REVIEW";

    @Column(name = "reviewed_by", length = 36)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
        createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getTestStepId() { return testStepId; }
    public void setTestStepId(String testStepId) { this.testStepId = testStepId; }
    public String getRunResultId() { return runResultId; }
    public void setRunResultId(String runResultId) { this.runResultId = runResultId; }
    public String getOldStrategy() { return oldStrategy; }
    public void setOldStrategy(String oldStrategy) { this.oldStrategy = oldStrategy; }
    public String getOldLocator() { return oldLocator; }
    public void setOldLocator(String oldLocator) { this.oldLocator = oldLocator; }
    public String getNewStrategy() { return newStrategy; }
    public void setNewStrategy(String newStrategy) { this.newStrategy = newStrategy; }
    public String getNewLocator() { return newLocator; }
    public void setNewLocator(String newLocator) { this.newLocator = newLocator; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getAiReasoning() { return aiReasoning; }
    public void setAiReasoning(String aiReasoning) { this.aiReasoning = aiReasoning; }
    public boolean isRetrySucceeded() { return retrySucceeded; }
    public void setRetrySucceeded(boolean retrySucceeded) { this.retrySucceeded = retrySucceeded; }
    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
