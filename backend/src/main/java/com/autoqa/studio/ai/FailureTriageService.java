package com.autoqa.studio.ai;

import com.autoqa.studio.authoring.TestCaseEntity;
import com.autoqa.studio.execution.orchestrator.StepExecutionLogEntity;
import com.autoqa.studio.execution.orchestrator.TestRunOrchestrator;
import com.autoqa.studio.execution.orchestrator.TestRunResultEntity;
import org.springframework.stereotype.Service;

@Service
public class FailureTriageService implements TestRunOrchestrator.FailureTriageHook {

    public record TriageResponse(
            String category,
            double confidenceScore,
            String summary,
            String suggestedFix,
            boolean isLikelyFlaky
    ) {}

    private final LlmGatewayService llmGateway;

    public FailureTriageService(LlmGatewayService llmGateway) {
        this.llmGateway = llmGateway;
    }

    @Override
    public void triageFailure(TestRunResultEntity result, TestCaseEntity testCase, StepExecutionLogEntity failedStep) {
        try {
            String prompt = """
                    Test Case Title: %s
                    Failed Step #%d (Locator: %s)
                    Error Message:
                    %s
                    Console Errors: %s
                    Network Errors: %s
                    """.formatted(
                    testCase.getTitle(),
                    failedStep.getStepOrder(),
                    failedStep.getEffectiveLocator(),
                    failedStep.getErrorMessage(),
                    failedStep.getConsoleErrorsJson(),
                    failedStep.getNetworkErrorsJson()
            );
            TriageResponse triage = llmGateway.invokeJson("FAILURE_TRIAGE_V1", prompt, TriageResponse.class);
            if (triage != null) {
                result.setAiTriageCategory(triage.category());
                result.setAiTriageSummary(triage.summary());
                result.setAiSuggestedFix(triage.suggestedFix());
            }
        } catch (Exception ignored) {
            // Triage is best-effort and must never fail a run record
        }
    }
}
