package com.autoqa.studio.execution.orchestrator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "step_execution_logs")
public class StepExecutionLogEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "run_result_id", length = 36, nullable = false)
    private String runResultId;

    @Column(name = "test_step_id", length = 36, nullable = false)
    private String testStepId;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(length = 24, nullable = false)
    private String status;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "effective_locator", length = 500)
    private String effectiveLocator;

    @Column(name = "screenshot_path", length = 500)
    private String screenshotPath;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "console_errors_json", columnDefinition = "JSON")
    private String consoleErrorsJson;

    @Column(name = "network_errors_json", columnDefinition = "JSON")
    private String networkErrorsJson;

    @Column(name = "executed_at", nullable = false)
    private Instant executedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
        if (executedAt == null) executedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRunResultId() { return runResultId; }
    public void setRunResultId(String runResultId) { this.runResultId = runResultId; }
    public String getTestStepId() { return testStepId; }
    public void setTestStepId(String testStepId) { this.testStepId = testStepId; }
    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public String getEffectiveLocator() { return effectiveLocator; }
    public void setEffectiveLocator(String effectiveLocator) { this.effectiveLocator = effectiveLocator; }
    public String getScreenshotPath() { return screenshotPath; }
    public void setScreenshotPath(String screenshotPath) { this.screenshotPath = screenshotPath; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getConsoleErrorsJson() { return consoleErrorsJson; }
    public void setConsoleErrorsJson(String consoleErrorsJson) { this.consoleErrorsJson = consoleErrorsJson; }
    public String getNetworkErrorsJson() { return networkErrorsJson; }
    public void setNetworkErrorsJson(String networkErrorsJson) { this.networkErrorsJson = networkErrorsJson; }
    public Instant getExecutedAt() { return executedAt; }
}
