package com.autoqa.studio.execution.orchestrator;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestRunResultRepository extends JpaRepository<TestRunResultEntity, String> {
    List<TestRunResultEntity> findByRunId(String runId);
    List<TestRunResultEntity> findByTestCaseIdOrderByStartedAtDesc(String testCaseId);
}
