package com.autoqa.studio.execution.orchestrator;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StepExecutionLogRepository extends JpaRepository<StepExecutionLogEntity, String> {
    List<StepExecutionLogEntity> findByRunResultIdOrderByStepOrderAsc(String runResultId);
}
