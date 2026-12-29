package com.autoqa.studio.ai;

import com.autoqa.studio.authoring.AuthoringService;
import com.autoqa.studio.authoring.TestCaseEntity;
import com.autoqa.studio.authoring.TestCaseRepository;
import com.autoqa.studio.authoring.TestSuiteEntity;
import com.autoqa.studio.authoring.TestSuiteRepository;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.rules.RuleResolutionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class AiAuthoringService {

    public record GeneratedStep(
            int stepOrder,
            String actionType,
            String intentDescription,
            String locatorStrategy,
            String locatorValue,
            String inputKey,
            String inputValue,
            Map<String, Object> config
    ) {}

    public record GeneratedPlanResponse(
            String title,
            String testType,
            List<String> preconditions,
            List<GeneratedStep> steps
    ) {}

    public record CompileCaseResponse(
            String caseId,
            boolean cacheHit,
            String planCacheHash,
            int stepCount
    ) {}

    public record GenerateStepsRequest(
            @NotBlank String scenario,
            String baseUrl,
            String globalRules,
            String inputDatasetKeys,
            String ariaSnapshot
    ) {}

    public record ExploreUrlRequest(
            @NotBlank String targetUrl,
            String pageTitle,
            String globalRules,
            String ariaSnapshot
    ) {}

    public record GenerateApiTestsRequest(
            @NotBlank String apiSpecOrCurl,
            String userNotes
    ) {}

    private final LlmGatewayService llmGateway;
    private final TestCaseRepository caseRepository;
    private final TestSuiteRepository suiteRepository;
    private final RuleResolutionService ruleResolutionService;
    private final AuthoringService authoringService;
    private final ObjectMapper objectMapper;

    public AiAuthoringService(
            LlmGatewayService llmGateway,
            TestCaseRepository caseRepository,
            TestSuiteRepository suiteRepository,
            RuleResolutionService ruleResolutionService,
            AuthoringService authoringService,
            ObjectMapper objectMapper
    ) {
        this.llmGateway = llmGateway;
        this.caseRepository = caseRepository;
        this.suiteRepository = suiteRepository;
        this.ruleResolutionService = ruleResolutionService;
        this.authoringService = authoringService;
        this.objectMapper = objectMapper;
    }

    public GeneratedPlanResponse generateSteps(GenerateStepsRequest req) {
        String userPrompt = """
                Target Base URL: %s
                Project Global Rules: %s
                Available Input Dataset Keys: %s
                Natural Language Scenario:
                %s
                Accessibility Tree Snapshot:
                %s
                """.formatted(
                safe(req.baseUrl()), safe(req.globalRules()), safe(req.inputDatasetKeys()),
                req.scenario(), safe(req.ariaSnapshot())
        );
        return llmGateway.invokeJson("NL_TO_TEST_STEPS_V1", userPrompt, GeneratedPlanResponse.class);
    }

    @Transactional
    public CompileCaseResponse compileAndCacheCase(String caseId, boolean forceRecompile) {
        String tenantId = TenantContext.requireTenantId();
        TestCaseEntity tc = caseRepository.findByIdAndTenantId(caseId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Test case not found: " + caseId));
        TestSuiteEntity suite = suiteRepository.findByIdAndTenantId(tc.getSuiteId(), tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Suite not found: " + tc.getSuiteId()));

        var effectiveRules = ruleResolutionService.resolveEffectiveRules(suite.getProjectId(), suite.getId(), tc.getId());
        String expectedHash = sha256(safe(tc.getNaturalLangPrompt()) + "::" + effectiveRules.aiRulesFingerprint());

        if (!forceRecompile
                && expectedHash.equals(tc.getPlanCacheHash())
                && tc.getCachedActionPlanJson() != null
                && !tc.getCachedActionPlanJson().isBlank()) {
            int existingSteps = authoringService.listSteps(caseId).size();
            return new CompileCaseResponse(caseId, true, expectedHash, existingSteps);
        }

        String rulesText = effectiveRules.aiInstructions().stream()
                .map(r -> "- " + r.name() + ": " + safe(r.instructionText()))
                .reduce("", (a, b) -> a + "\n" + b);

        GeneratedPlanResponse plan = generateSteps(new GenerateStepsRequest(
                safe(tc.getNaturalLangPrompt()).isBlank() ? tc.getTitle() : tc.getNaturalLangPrompt(),
                "{{env.BASE_URL}}",
                rulesText,
                safe(tc.getInputPayloadJson()),
                ""
        ));

        try {
            tc.setCachedActionPlanJson(objectMapper.writeValueAsString(plan));
            tc.setPlanCacheHash(expectedHash);
            caseRepository.save(tc);

            List<AuthoringService.SaveStepItem> stepItems = new ArrayList<>();
            if (plan.steps() != null) {
                for (GeneratedStep s : plan.steps()) {
                    String cfgJson = s.config() != null ? objectMapper.writeValueAsString(s.config()) : "{}";
                    stepItems.add(new AuthoringService.SaveStepItem(
                            s.actionType(), s.intentDescription(), s.locatorStrategy(),
                            s.locatorValue(), s.inputKey(), s.inputValue(), cfgJson, false
                    ));
                }
            }
            authoringService.replaceSteps(caseId, new AuthoringService.ReplaceStepsRequest(stepItems));
            return new CompileCaseResponse(caseId, false, expectedHash, stepItems.size());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to persist compiled action plan", ex);
        }
    }

    public JsonNode exploreUrl(ExploreUrlRequest req) {
        String prompt = """
                Target URL: %s
                Page Title: %s
                Project Global Rules: %s
                Live Accessibility Tree Snapshot:
                %s
                """.formatted(req.targetUrl(), safe(req.pageTitle()), safe(req.globalRules()), safe(req.ariaSnapshot()));
        return llmGateway.invokeJson("APP_EXPLORER_SUGGEST_V1", prompt, JsonNode.class);
    }

    public JsonNode generateApiTests(GenerateApiTestsRequest req) {
        String prompt = """
                API Specification / Sample Request:
                %s
                Additional Testing Focus:
                %s
                """.formatted(req.apiSpecOrCurl(), safe(req.userNotes()));
        return llmGateway.invokeJson("API_TEST_GENERATOR_V1", prompt, JsonNode.class);
    }

    private static String safe(String v) {
        return v == null ? "" : v;
    }

    private static String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
