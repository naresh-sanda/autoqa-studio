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
@Table(name = "test_steps")
public class TestStepEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "test_case_id", length = 36, nullable = false)
    private String testCaseId;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(name = "action_type", length = 48, nullable = false)
    private String actionType;

    @Column(name = "intent_description", length = 500, nullable = false)
    private String intentDescription;

    @Column(name = "locator_strategy", length = 32)
    private String locatorStrategy;

    @Column(name = "locator_value", length = 500)
    private String locatorValue;

    @Column(name = "input_key", length = 120)
    private String inputKey;

    @Column(name = "input_value", columnDefinition = "TEXT")
    private String inputValue;

    @Column(name = "config_json", columnDefinition = "JSON")
    private String configJson;

    @Column(name = "continue_on_failure", nullable = false)
    private boolean continueOnFailure;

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
    public String getTestCaseId() { return testCaseId; }
    public void setTestCaseId(String testCaseId) { this.testCaseId = testCaseId; }
    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getIntentDescription() { return intentDescription; }
    public void setIntentDescription(String intentDescription) { this.intentDescription = intentDescription; }
    public String getLocatorStrategy() { return locatorStrategy; }
    public void setLocatorStrategy(String locatorStrategy) { this.locatorStrategy = locatorStrategy; }
    public String getLocatorValue() { return locatorValue; }
    public void setLocatorValue(String locatorValue) { this.locatorValue = locatorValue; }
    public String getInputKey() { return inputKey; }
    public void setInputKey(String inputKey) { this.inputKey = inputKey; }
    public String getInputValue() { return inputValue; }
    public void setInputValue(String inputValue) { this.inputValue = inputValue; }
    public String getConfigJson() { return configJson; }
    public void setConfigJson(String configJson) { this.configJson = configJson; }
    public boolean isContinueOnFailure() { return continueOnFailure; }
    public void setContinueOnFailure(boolean continueOnFailure) { this.continueOnFailure = continueOnFailure; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
