package com.autoqa.studio.execution.orchestrator;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/v1/runs")
public class TestRunController {

    private final TestRunOrchestrator orchestrator;
    private final RunEventPublisher eventPublisher;

    public TestRunController(TestRunOrchestrator orchestrator, RunEventPublisher eventPublisher) {
        this.orchestrator = orchestrator;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public TestRunOrchestrator.TestRunDto triggerRun(@Valid @RequestBody TestRunOrchestrator.TriggerRunRequest request) {
        return orchestrator.triggerRun(request);
    }

    @GetMapping
    public List<TestRunOrchestrator.TestRunDto> listRuns(@RequestParam String projectId) {
        return orchestrator.listRuns(projectId);
    }

    @GetMapping("/{runId}")
    public TestRunOrchestrator.RunDetailResponse getRunDetail(@PathVariable String runId) {
        return orchestrator.getRunDetail(runId);
    }

    @GetMapping(value = "/{runId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamRun(@PathVariable String runId) {
        return eventPublisher.subscribe(runId);
    }
}
