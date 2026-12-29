package com.autoqa.studio.reporting;

import com.autoqa.studio.ai.LlmAuditLogEntity;
import com.autoqa.studio.ai.LlmAuditLogRepository;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.execution.orchestrator.TestRunEntity;
import com.autoqa.studio.execution.orchestrator.TestRunOrchestrator;
import com.autoqa.studio.execution.orchestrator.TestRunRepository;
import com.autoqa.studio.healing.LocatorHealingEventRepository;
import com.autoqa.studio.project.ProjectService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReportingController {

    public record ProjectAnalyticsDto(
            int totalRuns,
            int passedRuns,
            int failedRuns,
            double passRatePercent,
            int totalHealedSteps,
            int pendingHealingReviews,
            long recentLlmCalls,
            long avgLlmLatencyMs
    ) {}

    private final ProjectService projectService;
    private final TestRunOrchestrator orchestrator;
    private final TestRunRepository runRepository;
    private final LocatorHealingEventRepository healingRepository;
    private final LlmAuditLogRepository llmAuditRepository;

    public ReportingController(
            ProjectService projectService,
            TestRunOrchestrator orchestrator,
            TestRunRepository runRepository,
            LocatorHealingEventRepository healingRepository,
            LlmAuditLogRepository llmAuditRepository
    ) {
        this.projectService = projectService;
        this.orchestrator = orchestrator;
        this.runRepository = runRepository;
        this.healingRepository = healingRepository;
        this.llmAuditRepository = llmAuditRepository;
    }

    @GetMapping(value = "/runs/{runId}/junit.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String exportJunitXml(@PathVariable String runId) {
        var detail = orchestrator.getRunDetail(runId);
        var run = detail.run();
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append(String.format(
                "<testsuite name=\"AutoQA-Run-%s\" tests=\"%d\" failures=\"%d\" time=\"%.3f\">\n",
                run.id(), run.totalCases(), run.failedCases(),
                (run.durationMs() != null ? run.durationMs() : 0L) / 1000.0
        ));
        for (var r : detail.results()) {
            xml.append(String.format(
                    "  <testcase classname=\"autoqa.case\" name=\"%s\" time=\"%.3f\">\n",
                    escapeXml(r.testCaseId()), (r.durationMs() != null ? r.durationMs() : 0L) / 1000.0
            ));
            if ("FAILED".equals(r.status())) {
                xml.append(String.format(
                        "    <failure message=\"%s\">%s</failure>\n",
                        escapeXml(r.errorMessage() != null ? r.errorMessage() : "Test failed"),
                        escapeXml(r.aiTriageSummary() != null ? r.aiTriageSummary() : "")
                ));
            }
            xml.append("  </testcase>\n");
        }
        xml.append("</testsuite>\n");
        return xml.toString();
    }

    @GetMapping("/projects/{projectId}/analytics")
    public ProjectAnalyticsDto getProjectAnalytics(@PathVariable String projectId) {
        projectService.requireProject(projectId);
        String tenantId = TenantContext.requireTenantId();

        List<TestRunEntity> runs = runRepository.findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, tenantId);
        int total = runs.size();
        int passed = (int) runs.stream().filter(r -> "PASSED".equals(r.getStatus())).count();
        int failed = (int) runs.stream().filter(r -> "FAILED".equals(r.getStatus()) || "PARTIAL".equals(r.getStatus())).count();
        int healed = runs.stream().mapToInt(TestRunEntity::getHealedSteps).sum();
        double passRate = total == 0 ? 0.0 : Math.round((passed * 1000.0) / total) / 10.0;

        int pendingReviews = healingRepository
                .findByProjectIdAndTenantIdAndApprovalStatusOrderByCreatedAtDesc(projectId, tenantId, "PENDING_REVIEW")
                .size();

        List<LlmAuditLogEntity> audits = llmAuditRepository.findTop100ByTenantIdOrderByCreatedAtDesc(tenantId);
        long avgLatency = audits.isEmpty() ? 0L : Math.round(audits.stream().mapToLong(LlmAuditLogEntity::getLatencyMs).average().orElse(0));

        return new ProjectAnalyticsDto(total, passed, failed, passRate, healed, pendingReviews, audits.size(), avgLatency);
    }

    private static String escapeXml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
