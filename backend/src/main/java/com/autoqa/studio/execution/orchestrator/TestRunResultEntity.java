package com.autoqa.studio.execution.orchestrator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "test_run_results")
public class TestRunResultEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "run_id", length = 36, nullable = false)
    private String runId;

    @Column(name = "test_case_id", length = 36, nullable = false)
    private String testCaseId;

    @Column(length = 24, nullable = false)
    private String status = "QUEUED";

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "trace_path", length = 500)
    private String tracePath;

    @Column(name = "video_path", length = 500)
    private String videoPath;

    @Column(name = "ai_triage_category", length = 48)
    private String aiTriageCategory;

    @Column(name = "ai_triage_summary", columnDefinition = "TEXT")
    private String aiTriageSummary;

    @Column(name = "ai_suggested_fix", columnDefinition = "TEXT")
    private String aiSuggestedFix;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }
    public String getTestCaseId() { return testCaseId; }
    public void setTestCaseId(String testCaseId) { this.testCaseId = testCaseId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getTracePath() { return tracePath; }
    public void setTracePath(String tracePath) { this.tracePath = tracePath; }
    public String getVideoPath() { return videoPath; }
    public void setVideoPath(String videoPath) { this.videoPath = videoPath; }
    public String getAiTriageCategory() { return aiTriageCategory; }
    public void setAiTriageCategory(String aiTriageCategory) { this.aiTriageCategory = aiTriageCategory; }
    public String getAiTriageSummary() { return aiTriageSummary; }
    public void setAiTriageSummary(String aiTriageSummary) { this.aiTriageSummary = aiTriageSummary; }
    public String getAiSuggestedFix() { return aiSuggestedFix; }
    public void setAiSuggestedFix(String aiSuggestedFix) { this.aiSuggestedFix = aiSuggestedFix; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
}
