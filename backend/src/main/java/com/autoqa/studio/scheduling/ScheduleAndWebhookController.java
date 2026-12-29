package com.autoqa.studio.scheduling;

import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.execution.orchestrator.TestRunOrchestrator;
import com.autoqa.studio.project.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ScheduleAndWebhookController {

    public record ScheduleDto(
            String id,
            String projectId,
            String suiteId,
            String environmentId,
            String cronExpression,
            String timezone,
            String browser,
            boolean enabled,
            Instant lastRunAt
    ) {}

    public record CreateScheduleRequest(
            @NotBlank String suiteId,
            @NotBlank String environmentId,
            @NotBlank String cronExpression,
            String timezone,
            String browser
    ) {}

    public record CiWebhookRequest(
            @NotBlank String projectId,
            @NotBlank String suiteId,
            @NotBlank String environmentId,
            String browser,
            String gitBranch,
            String gitCommit,
            String pullRequest
    ) {}

    private final ProjectService projectService;
    private final TestScheduleRepository scheduleRepository;
    private final TestRunOrchestrator orchestrator;

    public ScheduleAndWebhookController(
            ProjectService projectService,
            TestScheduleRepository scheduleRepository,
            TestRunOrchestrator orchestrator
    ) {
        this.projectService = projectService;
        this.scheduleRepository = scheduleRepository;
        this.orchestrator = orchestrator;
    }

    @GetMapping("/projects/{projectId}/schedules")
    public List<ScheduleDto> listSchedules(@PathVariable String projectId) {
        projectService.requireProject(projectId);
        return scheduleRepository
                .findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, TenantContext.requireTenantId())
                .stream().map(ScheduleAndWebhookController::toDto).toList();
    }

    @PostMapping("/projects/{projectId}/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ScheduleDto createSchedule(
            @PathVariable String projectId,
            @Valid @RequestBody CreateScheduleRequest req
    ) {
        projectService.requireProject(projectId);
        TestScheduleEntity e = new TestScheduleEntity();
        e.setTenantId(TenantContext.requireTenantId());
        e.setProjectId(projectId);
        e.setSuiteId(req.suiteId());
        e.setEnvironmentId(req.environmentId());
        e.setCronExpression(req.cronExpression().trim());
        e.setTimezone(req.timezone() != null && !req.timezone().isBlank() ? req.timezone() : "UTC");
        e.setBrowser(req.browser() != null && !req.browser().isBlank() ? req.browser().toUpperCase() : "CHROMIUM");
        e.setEnabled(true);
        return toDto(scheduleRepository.save(e));
    }

    @PatchMapping("/schedules/{scheduleId}/toggle")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public ScheduleDto toggleSchedule(@PathVariable String scheduleId) {
        TestScheduleEntity e = scheduleRepository.findByIdAndTenantId(scheduleId, TenantContext.requireTenantId())
                .orElseThrow(() -> new IllegalArgumentException("Schedule not found: " + scheduleId));
        e.setEnabled(!e.isEnabled());
        return toDto(scheduleRepository.save(e));
    }

    @PostMapping("/webhooks/ci/trigger")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TestRunOrchestrator.TestRunDto triggerFromCi(@Valid @RequestBody CiWebhookRequest req) {
        String ciMeta = String.format(
                "{\"branch\":\"%s\",\"commit\":\"%s\",\"pr\":\"%s\"}",
                safe(req.gitBranch()), safe(req.gitCommit()), safe(req.pullRequest())
        );
        return orchestrator.triggerRun(new TestRunOrchestrator.TriggerRunRequest(
                req.projectId(), req.suiteId(), null, req.environmentId(),
                req.browser(), true, null, "CI_WEBHOOK", ciMeta
        ));
    }

    private static String safe(String v) {
        return v == null ? "" : v.replace("\"", "");
    }

    private static ScheduleDto toDto(TestScheduleEntity e) {
        return new ScheduleDto(
                e.getId(), e.getProjectId(), e.getSuiteId(), e.getEnvironmentId(),
                e.getCronExpression(), e.getTimezone(), e.getBrowser(), e.isEnabled(), e.getLastRunAt()
        );
    }
}
