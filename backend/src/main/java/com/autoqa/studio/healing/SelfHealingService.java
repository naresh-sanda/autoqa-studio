package com.autoqa.studio.healing;

import com.autoqa.studio.ai.LlmGatewayService;
import com.autoqa.studio.authoring.TestStepEntity;
import com.autoqa.studio.authoring.TestStepRepository;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.execution.orchestrator.TestRunOrchestrator;
import com.autoqa.studio.execution.orchestrator.TestRunResultEntity;
import com.autoqa.studio.execution.ui.AccessibilitySnapshotExtractor;
import com.autoqa.studio.execution.ui.PlaywrightRunner;
import com.autoqa.studio.project.ProjectEntity;
import com.microsoft.playwright.Page;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class SelfHealingService implements PlaywrightRunner.SelfHealHook, TestRunOrchestrator.HealingRecorderHook {

    public record LlmHealResponse(
            boolean found,
            String newStrategy,
            String newLocator,
            double confidenceScore,
            String reasoning
    ) {}

    public record HealingEventDto(
            String id,
            String projectId,
            String testStepId,
            String runResultId,
            String oldStrategy,
            String oldLocator,
            String newStrategy,
            String newLocator,
            BigDecimal confidenceScore,
            String aiReasoning,
            boolean retrySucceeded,
            String approvalStatus,
            Instant createdAt
    ) {}

    public record HealingDecisionRequest(@NotBlank String decision) {}

    private final AccessibilitySnapshotExtractor snapshotExtractor;
    private final LlmGatewayService llmGateway;
    private final LocatorHealingEventRepository healingRepository;
    private final TestStepRepository stepRepository;

    public SelfHealingService(
            AccessibilitySnapshotExtractor snapshotExtractor,
            LlmGatewayService llmGateway,
            LocatorHealingEventRepository healingRepository,
            TestStepRepository stepRepository
    ) {
        this.snapshotExtractor = snapshotExtractor;
        this.llmGateway = llmGateway;
        this.healingRepository = healingRepository;
        this.stepRepository = stepRepository;
    }

    @Override
    public Optional<PlaywrightRunner.HealedLocatorProposal> tryHeal(Page page, TestStepEntity step, String effectiveLocator) {
        try {
            var snapshot = snapshotExtractor.capture(page);
            String prompt = """
                    Current Page URL: %s
                    Step Action: %s
                    Step Intent: %s
                    Failed Strategy: %s
                    Failed Locator: %s
                    Live Accessibility Tree Snapshot:
                    %s
                    Sanitized Interactive DOM Fallback:
                    %s
                    """.formatted(
                    page.url(), step.getActionType(), step.getIntentDescription(),
                    step.getLocatorStrategy(), effectiveLocator,
                    snapshot.ariaSnapshot(), snapshot.sanitizedDom()
            );

            LlmHealResponse response = llmGateway.invokeJson("SELF_HEAL_LOCATOR_V1", prompt, LlmHealResponse.class);
            if (response == null || !response.found() || response.newLocator() == null || response.newLocator().isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new PlaywrightRunner.HealedLocatorProposal(
                    response.newStrategy() != null ? response.newStrategy() : "CSS",
                    response.newLocator(),
                    response.confidenceScore(),
                    response.reasoning() != null ? response.reasoning() : "Resolved via ARIA/DOM snapshot"
            ));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    @Override
    @Transactional
    public void recordHealing(
            String tenantId,
            String projectId,
            TestStepEntity step,
            TestRunResultEntity runResult,
            PlaywrightRunner.HealedLocatorProposal proposal,
            boolean retrySucceeded,
            ProjectEntity project
    ) {
        BigDecimal confidence = BigDecimal.valueOf(proposal.confidenceScore()).setScale(3, RoundingMode.HALF_UP);
        boolean autoPromote = retrySucceeded
                && project.getAutoPromoteThreshold() != null
                && confidence.compareTo(project.getAutoPromoteThreshold()) >= 0;

        LocatorHealingEventEntity event = new LocatorHealingEventEntity();
        event.setTenantId(tenantId);
        event.setProjectId(projectId);
        event.setTestStepId(step.getId());
        event.setRunResultId(runResult.getId());
        event.setOldStrategy(step.getLocatorStrategy());
        event.setOldLocator(step.getLocatorValue() != null ? step.getLocatorValue() : "");
        event.setNewStrategy(proposal.strategy());
        event.setNewLocator(proposal.locator());
        event.setConfidenceScore(confidence);
        event.setAiReasoning(proposal.reasoning());
        event.setRetrySucceeded(retrySucceeded);
        event.setApprovalStatus(autoPromote ? "AUTO_PROMOTED" : "PENDING_REVIEW");
        healingRepository.save(event);

        if (autoPromote) {
            promoteLocator(step.getId(), proposal.strategy(), proposal.locator());
        }
    }

    @Transactional(readOnly = true)
    public List<HealingEventDto> listEvents(String projectId, String status) {
        String tenantId = TenantContext.requireTenantId();
        List<LocatorHealingEventEntity> list = (status != null && !status.isBlank())
                ? healingRepository.findByProjectIdAndTenantIdAndApprovalStatusOrderByCreatedAtDesc(projectId, tenantId, status.toUpperCase())
                : healingRepository.findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, tenantId);
        return list.stream().map(SelfHealingService::toDto).toList();
    }

    @Transactional
    public HealingEventDto decide(String eventId, String decision) {
        String normalized = decision.trim().toUpperCase();
        if (!normalized.equals("APPROVED") && !normalized.equals("REJECTED")) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED");
        }
        LocatorHealingEventEntity event = healingRepository.findByIdAndTenantId(eventId, TenantContext.requireTenantId())
                .orElseThrow(() -> new IllegalArgumentException("Healing event not found: " + eventId));

        event.setApprovalStatus(normalized);
        event.setReviewedBy(TenantContext.requireUserId());
        event.setReviewedAt(Instant.now());
        healingRepository.save(event);

        if ("APPROVED".equals(normalized)) {
            promoteLocator(event.getTestStepId(), event.getNewStrategy(), event.getNewLocator());
        }
        return toDto(event);
    }

    private void promoteLocator(String testStepId, String newStrategy, String newLocator) {
        stepRepository.findById(testStepId).ifPresent(step -> {
            step.setLocatorStrategy(newStrategy);
            step.setLocatorValue(newLocator);
            stepRepository.save(step);
        });
    }

    private static HealingEventDto toDto(LocatorHealingEventEntity e) {
        return new HealingEventDto(
                e.getId(), e.getProjectId(), e.getTestStepId(), e.getRunResultId(),
                e.getOldStrategy(), e.getOldLocator(), e.getNewStrategy(), e.getNewLocator(),
                e.getConfidenceScore(), e.getAiReasoning(), e.isRetrySucceeded(),
                e.getApprovalStatus(), e.getCreatedAt()
        );
    }
}
