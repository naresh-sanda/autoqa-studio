package com.autoqa.studio.execution.orchestrator;

import com.autoqa.studio.authoring.TestCaseEntity;
import com.autoqa.studio.authoring.TestCaseRepository;
import com.autoqa.studio.authoring.TestStepEntity;
import com.autoqa.studio.authoring.TestStepRepository;
import com.autoqa.studio.common.CryptoService;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.execution.api.ApiStepRunner;
import com.autoqa.studio.execution.guardrails.ExecutableRuleEnforcer;
import com.autoqa.studio.execution.ui.PlaywrightRunner;
import com.autoqa.studio.project.EncryptedSecretEntity;
import com.autoqa.studio.project.EncryptedSecretRepository;
import com.autoqa.studio.project.EnvironmentEntity;
import com.autoqa.studio.project.EnvironmentRepository;
import com.autoqa.studio.project.ProjectEntity;
import com.autoqa.studio.project.ProjectService;
import com.autoqa.studio.rules.RuleResolutionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class TestRunOrchestrator {

    public interface FailureTriageHook {
        void triageFailure(TestRunResultEntity result, TestCaseEntity testCase, StepExecutionLogEntity failedStep);
    }

    public interface HealingRecorderHook {
        void recordHealing(
                String tenantId,
                String projectId,
                TestStepEntity step,
                TestRunResultEntity runResult,
                PlaywrightRunner.HealedLocatorProposal proposal,
                boolean retrySucceeded,
                ProjectEntity project
        );
    }

    public record TriggerRunRequest(
            @NotBlank String projectId,
            String suiteId,
            String testCaseId,
            @NotBlank String environmentId,
            String browser,
            Boolean headless,
            String datasetOverrideJson,
            String triggerSource,
            String ciMetadataJson
    ) {}

    public record TestRunDto(
            String id,
            String projectId,
            String suiteId,
            String environmentId,
            String triggerSource,
            String browser,
            String status,
            int totalCases,
            int passedCases,
            int failedCases,
            int healedSteps,
            Long durationMs,
            Instant startedAt,
            Instant finishedAt,
            Instant createdAt
    ) {}

    public record StepLogDto(
            String id,
            String testStepId,
            int stepOrder,
            String status,
            Long durationMs,
            String effectiveLocator,
            String screenshotPath,
            String errorMessage
    ) {}

    public record RunResultDetailDto(
            String id,
            String testCaseId,
            String status,
            Long durationMs,
            String errorMessage,
            String tracePath,
            String aiTriageCategory,
            String aiTriageSummary,
            String aiSuggestedFix,
            List<StepLogDto> steps
    ) {}

    public record RunDetailResponse(TestRunDto run, List<RunResultDetailDto> results) {}

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final ProjectService projectService;
    private final EnvironmentRepository environmentRepository;
    private final EncryptedSecretRepository secretRepository;
    private final CryptoService cryptoService;
    private final TestCaseRepository caseRepository;
    private final TestStepRepository stepRepository;
    private final TestRunRepository runRepository;
    private final TestRunResultRepository resultRepository;
    private final StepExecutionLogRepository stepLogRepository;
    private final RuleResolutionService ruleResolutionService;
    private final ExecutableRuleEnforcer ruleEnforcer;
    private final VariableResolver variableResolver;
    private final ApiStepRunner apiStepRunner;
    private final PlaywrightRunner playwrightRunner;
    private final RunEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<PlaywrightRunner.SelfHealHook> selfHealHookProvider;
    private final ObjectProvider<HealingRecorderHook> healingRecorderProvider;
    private final ObjectProvider<FailureTriageHook> failureTriageProvider;

    public TestRunOrchestrator(
            ProjectService projectService,
            EnvironmentRepository environmentRepository,
            EncryptedSecretRepository secretRepository,
            CryptoService cryptoService,
            TestCaseRepository caseRepository,
            TestStepRepository stepRepository,
            TestRunRepository runRepository,
            TestRunResultRepository resultRepository,
            StepExecutionLogRepository stepLogRepository,
            RuleResolutionService ruleResolutionService,
            ExecutableRuleEnforcer ruleEnforcer,
            VariableResolver variableResolver,
            ApiStepRunner apiStepRunner,
            PlaywrightRunner playwrightRunner,
            RunEventPublisher eventPublisher,
            ObjectMapper objectMapper,
            ObjectProvider<PlaywrightRunner.SelfHealHook> selfHealHookProvider,
            ObjectProvider<HealingRecorderHook> healingRecorderProvider,
            ObjectProvider<FailureTriageHook> failureTriageProvider
    ) {
        this.projectService = projectService;
        this.environmentRepository = environmentRepository;
        this.secretRepository = secretRepository;
        this.cryptoService = cryptoService;
        this.caseRepository = caseRepository;
        this.stepRepository = stepRepository;
        this.runRepository = runRepository;
        this.resultRepository = resultRepository;
        this.stepLogRepository = stepLogRepository;
        this.ruleResolutionService = ruleResolutionService;
        this.ruleEnforcer = ruleEnforcer;
        this.variableResolver = variableResolver;
        this.apiStepRunner = apiStepRunner;
        this.playwrightRunner = playwrightRunner;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
        this.selfHealHookProvider = selfHealHookProvider;
        this.healingRecorderProvider = healingRecorderProvider;
        this.failureTriageProvider = failureTriageProvider;
    }

    @Transactional
    public TestRunDto triggerRun(TriggerRunRequest req) {
        ProjectEntity project = projectService.requireProject(req.projectId());
        EnvironmentEntity env = environmentRepository.findByIdAndProjectId(req.environmentId(), project.getId())
                .orElseThrow(() -> new IllegalArgumentException("Environment not found: " + req.environmentId()));

        String tenantId = TenantContext.requireTenantId();
        List<TestCaseEntity> cases;
        if (req.testCaseId() != null && !req.testCaseId().isBlank()) {
            TestCaseEntity tc = caseRepository.findByIdAndTenantId(req.testCaseId(), tenantId)
                    .orElseThrow(() -> new IllegalArgumentException("Test case not found: " + req.testCaseId()));
            cases = List.of(tc);
        } else if (req.suiteId() != null && !req.suiteId().isBlank()) {
            cases = caseRepository.findBySuiteIdAndTenantIdOrderByCreatedAtDesc(req.suiteId(), tenantId);
        } else {
            throw new IllegalArgumentException("Either suiteId or testCaseId must be provided");
        }

        TestRunEntity run = new TestRunEntity();
        run.setTenantId(tenantId);
        run.setProjectId(project.getId());
        run.setSuiteId(req.suiteId());
        run.setEnvironmentId(env.getId());
        run.setTriggerSource(req.triggerSource() != null ? req.triggerSource() : "MANUAL");
        run.setTriggeredBy(TenantContext.get() != null ? TenantContext.get().userId() : null);
        run.setBrowser(req.browser() != null && !req.browser().isBlank() ? req.browser().toUpperCase() : project.getDefaultBrowser());
        run.setHeadless(req.headless() == null || req.headless());
        run.setStatus("QUEUED");
        run.setTotalCases(cases.size());
        run.setCiMetadataJson(req.ciMetadataJson());
        runRepository.save(run);

        TenantContext.Principal capturedPrincipal = TenantContext.get();
        executor.submit(() -> executeRunAsync(run.getId(), project, env, cases, req.datasetOverrideJson(), capturedPrincipal));
        return toDto(run);
    }

    @Transactional(readOnly = true)
    public List<TestRunDto> listRuns(String projectId) {
        projectService.requireProject(projectId);
        return runRepository.findByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, TenantContext.requireTenantId())
                .stream().map(TestRunOrchestrator::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RunDetailResponse getRunDetail(String runId) {
        TestRunEntity run = runRepository.findByIdAndTenantId(runId, TenantContext.requireTenantId())
                .orElseThrow(() -> new IllegalArgumentException("Test run not found: " + runId));
        List<RunResultDetailDto> results = resultRepository.findByRunId(runId).stream()
                .map(r -> new RunResultDetailDto(
                        r.getId(), r.getTestCaseId(), r.getStatus(), r.getDurationMs(),
                        r.getErrorMessage(), r.getTracePath(),
                        r.getAiTriageCategory(), r.getAiTriageSummary(), r.getAiSuggestedFix(),
                        stepLogRepository.findByRunResultIdOrderByStepOrderAsc(r.getId()).stream()
                                .map(s -> new StepLogDto(
                                        s.getId(), s.getTestStepId(), s.getStepOrder(), s.getStatus(),
                                        s.getDurationMs(), s.getEffectiveLocator(), s.getScreenshotPath(), s.getErrorMessage()
                                )).toList()
                ))
                .toList();
        return new RunDetailResponse(toDto(run), results);
    }

    private void executeRunAsync(
            String runId,
            ProjectEntity project,
            EnvironmentEntity env,
            List<TestCaseEntity> cases,
            String datasetOverrideJson,
            TenantContext.Principal principal
    ) {
        TenantContext.set(principal);
        long runStart = System.currentTimeMillis();
        TestRunEntity run = runRepository.findById(runId).orElseThrow();
        run.setStatus("RUNNING");
        run.setStartedAt(Instant.now());
        runRepository.save(run);
        eventPublisher.publish(runId, "RUN_STARTED", null, null, "RUNNING", "Started test run (" + cases.size() + " cases)");

        Map<String, String> envVars = buildEnvMap(env);
        Map<String, String> decryptedSecrets = decryptProjectSecrets(project.getId(), env.getId(), run.getTenantId());

        int passed = 0;
        int failed = 0;
        int healedTotal = 0;

        for (TestCaseEntity tc : cases) {
            TestRunResultEntity res = new TestRunResultEntity();
            res.setRunId(runId);
            res.setTestCaseId(tc.getId());
            res.setStatus("RUNNING");
            res.setStartedAt(Instant.now());
            resultRepository.save(res);

            long caseStart = System.currentTimeMillis();
            boolean casePassed = true;
            StepExecutionLogEntity lastFailedLog = null;

            var effectiveRules = ruleResolutionService.resolveEffectiveRules(project.getId(), tc.getSuiteId(), tc.getId());
            List<TestStepEntity> steps = stepRepository.findByTestCaseIdOrderByStepOrderAsc(tc.getId());
            Map<String, Object> dataset = new HashMap<>(variableResolver.parseJsonMap(tc.getInputPayloadJson()));
            dataset.putAll(variableResolver.parseJsonMap(datasetOverrideJson));
            var ctx = new VariableResolver.ResolutionContext(envVars, decryptedSecrets, dataset, new HashMap<>());
            var apiState = new ApiStepRunner.ApiSessionState();

            boolean needsBrowser = steps.stream().anyMatch(s -> !apiStepRunner.supports(s.getActionType()));

            if (needsBrowser) {
                try (Playwright playwright = Playwright.create();
                     Browser browser = playwrightRunner.launchBrowser(playwright, run.getBrowser(), run.isHeadless());
                     BrowserContext context = browser.newContext()) {
                    playwrightRunner.startTracing(context);
                    Page page = context.newPage();

                    List<String> consoleErrors = new ArrayList<>();
                    List<String> network5xx = new ArrayList<>();
                    page.onConsoleMessage(msg -> {
                        if ("error".equalsIgnoreCase(msg.type())) consoleErrors.add(msg.text());
                    });
                    page.onResponse(resp -> {
                        if (resp.status() >= 500) network5xx.add(resp.status() + " " + resp.url());
                    });

                    List<String> spinnerSelectors = ruleEnforcer.extractWaitForHiddenSelectors(effectiveRules.executableGuardrails());
                    for (TestStepEntity step : steps) {
                        consoleErrors.clear();
                        network5xx.clear();
                        long stepStart = System.currentTimeMillis();
                        StepExecutionLogEntity logEntity = new StepExecutionLogEntity();
                        logEntity.setRunResultId(res.getId());
                        logEntity.setTestStepId(step.getId());
                        logEntity.setStepOrder(step.getStepOrder());

                        try {
                            ruleEnforcer.enforcePreStep(effectiveRules.executableGuardrails(), env.getName(), step.getActionType(), step.getIntentDescription(), null);
                            if (apiStepRunner.supports(step.getActionType())) {
                                long latency = apiStepRunner.execute(step, ctx, apiState);
                                ruleEnforcer.enforcePostStep(effectiveRules.executableGuardrails(), consoleErrors, network5xx, latency);
                                logEntity.setStatus("PASSED");
                            } else {
                                playwrightRunner.waitForSpinnersHidden(page, spinnerSelectors, project.getDefaultTimeoutMs());
                                var outcome = playwrightRunner.executeStep(
                                        page, step, ctx, project.getDefaultTimeoutMs(), runId,
                                        project.isAutoHealEnabled(), selfHealHookProvider.getIfAvailable()
                                );
                                logEntity.setStatus(outcome.status());
                                logEntity.setEffectiveLocator(outcome.effectiveLocator());
                                logEntity.setScreenshotPath(outcome.screenshotPath());
                                logEntity.setErrorMessage(variableResolver.redactSecrets(outcome.errorMessage(), decryptedSecrets));
                                if (outcome.healedProposal() != null) {
                                    boolean healOk = "HEALED".equals(outcome.status());
                                    if (healOk) healedTotal++;
                                    var recorder = healingRecorderProvider.getIfAvailable();
                                    if (recorder != null) {
                                        recorder.recordHealing(run.getTenantId(), project.getId(), step, res, outcome.healedProposal(), healOk, project);
                                    }
                                }
                                if (!"FAILED".equals(outcome.status())) {
                                    ruleEnforcer.enforcePostStep(effectiveRules.executableGuardrails(), consoleErrors, network5xx, 0);
                                }
                            }
                        } catch (Exception ex) {
                            logEntity.setStatus("FAILED");
                            logEntity.setErrorMessage(variableResolver.redactSecrets(ex.getMessage(), decryptedSecrets));
                            logEntity.setScreenshotPath(playwrightRunner.captureScreenshot(page, runId, step.getId()));
                        }

                        logEntity.setDurationMs(System.currentTimeMillis() - stepStart);
                        logEntity.setConsoleErrorsJson(toJsonSafe(consoleErrors));
                        logEntity.setNetworkErrorsJson(toJsonSafe(network5xx));
                        stepLogRepository.save(logEntity);
                        eventPublisher.publish(runId, "STEP_" + logEntity.getStatus(), tc.getId(), step.getStepOrder(), logEntity.getStatus(), step.getIntentDescription());

                        if ("FAILED".equals(logEntity.getStatus())) {
                            casePassed = false;
                            lastFailedLog = logEntity;
                            if (!step.isContinueOnFailure()) break;
                        }
                    }

                    res.setTracePath(playwrightRunner.stopTracing(context, runId, tc.getId()));
                } catch (Exception fatal) {
                    casePassed = false;
                    res.setErrorMessage(variableResolver.redactSecrets(fatal.getMessage(), decryptedSecrets));
                }
            } else {
                // Pure API test case — no browser launch overhead
                for (TestStepEntity step : steps) {
                    long stepStart = System.currentTimeMillis();
                    StepExecutionLogEntity logEntity = new StepExecutionLogEntity();
                    logEntity.setRunResultId(res.getId());
                    logEntity.setTestStepId(step.getId());
                    logEntity.setStepOrder(step.getStepOrder());
                    try {
                        ruleEnforcer.enforcePreStep(effectiveRules.executableGuardrails(), env.getName(), step.getActionType(), step.getIntentDescription(), null);
                        long latency = apiStepRunner.execute(step, ctx, apiState);
                        ruleEnforcer.enforcePostStep(effectiveRules.executableGuardrails(), List.of(), List.of(), latency);
                        logEntity.setStatus("PASSED");
                    } catch (Exception ex) {
                        logEntity.setStatus("FAILED");
                        logEntity.setErrorMessage(variableResolver.redactSecrets(ex.getMessage(), decryptedSecrets));
                    }
                    logEntity.setDurationMs(System.currentTimeMillis() - stepStart);
                    stepLogRepository.save(logEntity);
                    eventPublisher.publish(runId, "STEP_" + logEntity.getStatus(), tc.getId(), step.getStepOrder(), logEntity.getStatus(), step.getIntentDescription());
                    if ("FAILED".equals(logEntity.getStatus())) {
                        casePassed = false;
                        lastFailedLog = logEntity;
                        if (!step.isContinueOnFailure()) break;
                    }
                }
            }

            res.setStatus(casePassed ? "PASSED" : "FAILED");
            res.setDurationMs(System.currentTimeMillis() - caseStart);
            res.setFinishedAt(Instant.now());
            if (!casePassed && lastFailedLog != null) {
                res.setErrorMessage(lastFailedLog.getErrorMessage());
                var triageHook = failureTriageProvider.getIfAvailable();
                if (triageHook != null) {
                    triageHook.triageFailure(res, tc, lastFailedLog);
                }
            }
            resultRepository.save(res);
            if (casePassed) passed++; else failed++;
        }

        run.setPassedCases(passed);
        run.setFailedCases(failed);
        run.setHealedSteps(healedTotal);
        run.setDurationMs(System.currentTimeMillis() - runStart);
        run.setFinishedAt(Instant.now());
        run.setStatus(failed == 0 ? "PASSED" : (passed == 0 ? "FAILED" : "PARTIAL"));
        runRepository.save(run);
        eventPublisher.publish(runId, "RUN_COMPLETED", null, null, run.getStatus(), "Run completed: " + passed + " passed, " + failed + " failed");
        TenantContext.clear();
    }

    private Map<String, String> buildEnvMap(EnvironmentEntity env) {
        Map<String, String> map = new HashMap<>();
        map.put("BASE_URL", env.getBaseUrl());
        if (env.getApiBaseUrl() != null) map.put("API_BASE_URL", env.getApiBaseUrl());
        variableResolver.parseJsonMap(env.getVariablesJson()).forEach((k, v) -> map.put(k, String.valueOf(v)));
        return map;
    }

    private Map<String, String> decryptProjectSecrets(String projectId, String envId, String tenantId) {
        Map<String, String> resolved = new HashMap<>();
        List<EncryptedSecretEntity> secrets = secretRepository.findByProjectIdAndTenantIdOrderBySecretKeyAsc(projectId, tenantId);
        for (EncryptedSecretEntity s : secrets) {
            if (s.getEnvironmentId() == null || s.getEnvironmentId().equals(envId)) {
                resolved.put(s.getSecretKey(), cryptoService.decrypt(s.getCiphertextB64(), s.getIvB64()));
            }
        }
        return resolved;
    }

    private String toJsonSafe(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private static TestRunDto toDto(TestRunEntity e) {
        return new TestRunDto(
                e.getId(), e.getProjectId(), e.getSuiteId(), e.getEnvironmentId(),
                e.getTriggerSource(), e.getBrowser(), e.getStatus(), e.getTotalCases(),
                e.getPassedCases(), e.getFailedCases(), e.getHealedSteps(),
                e.getDurationMs(), e.getStartedAt(), e.getFinishedAt(), e.getCreatedAt()
        );
    }
}
