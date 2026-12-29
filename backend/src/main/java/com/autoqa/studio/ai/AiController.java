package com.autoqa.studio.ai;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AiController {

    private final AiAuthoringService aiAuthoringService;

    public AiController(AiAuthoringService aiAuthoringService) {
        this.aiAuthoringService = aiAuthoringService;
    }

    @PostMapping("/cases/{caseId}/compile")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AiAuthoringService.CompileCaseResponse compileCase(
            @PathVariable String caseId,
            @RequestParam(defaultValue = "false") boolean force
    ) {
        return aiAuthoringService.compileAndCacheCase(caseId, force);
    }

    @PostMapping("/ai/generate-steps")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AiAuthoringService.GeneratedPlanResponse generateSteps(
            @Valid @RequestBody AiAuthoringService.GenerateStepsRequest request
    ) {
        return aiAuthoringService.generateSteps(request);
    }

    @PostMapping("/ai/explore-url")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public JsonNode exploreUrl(@Valid @RequestBody AiAuthoringService.ExploreUrlRequest request) {
        return aiAuthoringService.exploreUrl(request);
    }

    @PostMapping("/ai/generate-api-tests")
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public JsonNode generateApiTests(@Valid @RequestBody AiAuthoringService.GenerateApiTestsRequest request) {
        return aiAuthoringService.generateApiTests(request);
    }
}
